package com.example.orbitalcannon.client;

import com.example.orbitalcannon.StrikeTimeline;

import com.example.orbitalcannon.OrbitalCannonMod;
import com.example.orbitalcannon.network.OrbitalBeamPayload;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.renderpearl.frontend.FrontendCommandEncoder;
import net.fabricmc.fabric.api.client.rendering.v1.level.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.ArrayList;
import java.util.List;

/** Independent GPU overlay; never changes authoritative strike mechanics. */
public final class GpuProbe {
    private static final Logger LOG = LoggerFactory.getLogger("OrbitalCannon/GPU");
    private static final Vector4f WHITE = new Vector4f(1,1,1,1);
    private static final Vector3f ZERO = new Vector3f();
    private static final Matrix4f IDENTITY = new Matrix4f();
    private record Strike(OrbitalBeamPayload packet, ClientLevel world, long started) {}
    private record Column(double x,double y,double z,double height,double age,double charge, boolean preview,double mainRadius) {}
    private static final List<Strike> STRIKES = new ArrayList<>();
    private static List<Column> extracted = List.of();
    private static ClientLevel lastWorld;
    private static RenderSettings settings;
    private static RenderPipeline pipeline;
    // Same-frame camera snapshot from a successful real world draw. Never reuse across frames.
    private record EclipseView(Column column, Vec3 camera, Matrix4f view, GpuBufferSlice projection, ContourTerrain.Snapshot terrain) {}
    private static ContourTerrain.Builder terrainBuilder;
    private static ContourTerrain.Snapshot terrainSnapshot;
    private static boolean terrainWarning;
    private static EclipseView eclipseView;
    private static Vec3 preparedCamera;
    private static final CinematicRenderer CINEMATIC = new CinematicRenderer();
    private static final PlasmaPipeline PLASMA = new PlasmaPipeline();
    private static CompiledRenderPipeline preparedPipeline;
    private static final Matrix4f PLASMA_PARAMS = new Matrix4f();
    private static boolean preparedPlasma, plasmaDrawFailed;
    private static long plasmaDraws, stockDraws;
    private static StagedVertexBuffer buffer;
    private static StagedVertexBuffer.Draw prepared;
    private static boolean frameUsed, failed, drawnThisFrame;
    private static long extractions, prepares, uploads, hooks, draws, skipped, lastReport, lastDraw, previewStart;
    private static String status = "initializing";
    private static boolean sodium, iris;
    private GpuProbe() {}

    public static void initialize(RenderSettings config) {
        settings = config;
        sodium = FabricLoader.getInstance().isModLoaded("sodium");
        iris = FabricLoader.getInstance().isModLoaded("iris");
        if (config.mode() != RenderSettings.Mode.VANILLA) {
            try {
                // Only the stock shader is registered at startup. Optional GLSL compiles in-world.
                var builder = RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                        .withLocation(Identifier.fromNamespaceAndPath("orbitalcannon", "pipeline/gpu_probe"))
                        .withPrimitiveTopology(PrimitiveTopology.QUADS)
                        .withCull(false)
                        .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE)))
                        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false));
                pipeline = RenderPipelines.register(builder.build());
                status = "registered; awaiting world";
            } catch (RuntimeException e) { fail("pipeline registration",e); }
        } else status = "VANILLA selected";
        LOG.info("mode={} quality={} shader={} registered={} sodium={} iris={} (shaderpack status not inspected)",
                config.mode(),config.quality(),config.experimentalShader()?"optional runtime plasma":"stock GLSL",pipeline!=null,sodium,iris);
        if (config.cinematicBlackout() && config.mode()!=RenderSettings.Mode.VANILLA) CINEMATIC.initialize();
        LevelExtractionEvents.END_EXTRACTION.register(GpuProbe::extract);
        LevelRenderEvents.BEFORE_RENDER_PASS.register(GpuProbe::prepare);
        LevelRenderEvents.END_MAIN.register(c -> {
            CINEMATIC.captureWorldDepth(c.gameRenderer(),settings.depthAwareEclipse() && eclipseView!=null);
            endFrame();
        });
    }

    public static boolean holdingRemote(Minecraft mc) {
        return mc.player != null && (mc.player.getMainHandItem().is(OrbitalCannonMod.ORBITAL_REMOTE)
                || mc.player.getOffhandItem().is(OrbitalCannonMod.ORBITAL_REMOTE));
    }
    public static void receive(OrbitalBeamPayload p, ClientLevel world) {
        if (world == null || settings.mode()==RenderSettings.Mode.VANILLA) return;
        if (STRIKES.size() >= 8) STRIKES.remove(0);
        STRIKES.add(new Strike(p,world,System.nanoTime()));
        LOG.info("strike packet received at {},{},{} chargeTicks={}",p.x(),p.groundY(),p.z(),p.chargeTicks());
    }
    private static void extract(LevelExtractionContext ctx) {
        extractions++;
        eclipseView=null;
        long now = System.nanoTime();
        StudioPreset.poll(FabricLoader.getInstance().getConfigDir(),now,LOG::info);
        if (lastWorld != ctx.level()) {
            STRIKES.removeIf(s -> s.world()!=ctx.level());
            lastWorld = ctx.level();
            terrainBuilder=null;terrainSnapshot=null;terrainWarning=false;
            previewStart = 0;
        }
        if (pipeline == null || failed) { extracted = List.of(); terrainBuilder=null;terrainSnapshot=null;report(now); return; }
        List<Column> next = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        // The non-firing preview is now the reference-style target reticle,
        // not a miniature singularity. Use the same lock/aim as the HUD.
        if(settings.preview()&&holdingRemote(mc)&&STRIKES.isEmpty()
                &&mc.gui.screen()==null&&mc.gui.overlay()==null){
            var pos=TargetHudState.displayTarget();
            if(pos!=null){
                if(previewStart==0)previewStart=now;
                next.add(new Column(pos.getX()+.5,pos.getY()+.14,pos.getZ()+.5,10,
                        (now-previewStart)/50_000_000.0,240,true,StudioPreset.current().mainOrbRadius()));
            }
        }
        if(next.isEmpty())previewStart=0;
        STRIKES.removeIf(s -> s.world()!=ctx.level() || (now-s.started())/50_000_000.0 >= s.packet().chargeTicks()+CinematicBlackout.retireAfterImpact(s.packet().chargeTicks()));
        for (Strike strike:STRIKES) {
            var p = strike.packet();
            double age = (now-strike.started())/50_000_000.0;
            next.add(new Column(p.x()+.5,p.groundY()+.4,p.z()+.5,
                    Math.max(1,p.satelliteY()-p.groundY()),age,p.chargeTicks(),false,Math.max(5,Math.min(65,p.radiusTenths()/10.0))));
        }
        extracted = List.copyOf(next);
        extractContours(ctx.level(), now);
        report(now);
    }
    /** World reads only during extraction, never in a GPU pass or late composite. */
    private static void extractContours(ClientLevel level,long now){
        Column target=null;
        if(settings.cinematicBlackout())for(Column col:extracted)if(!col.preview()){target=col;break;}
        if(target==null||terrainWarning){terrainBuilder=null;terrainSnapshot=null;return;}
        int step=switch(settings.quality()){case PERFORMANCE -> 4;case HIGH -> 3;case ULTRA,CINEMATIC -> 2;};
        try{
            if(terrainBuilder==null||!terrainBuilder.matches(target.x(),target.z(),step)){
                terrainBuilder=new ContourTerrain.Builder(target.x(),target.z(),step);terrainSnapshot=null;
            }
            final int ground=(int)Math.floor(target.y());
            terrainSnapshot=terrainBuilder.advance((bx,bz)->level.hasChunkAt(new BlockPos(bx,ground,bz))
                    ?level.getHeight(Heightmap.Types.MOTION_BLOCKING,bx,bz):ContourTerrain.UNKNOWN,1024,now);
        }catch(RuntimeException error){
            terrainBuilder=null;terrainSnapshot=null;
            if(!terrainWarning){terrainWarning=true;LOG.warn("Terrain contour extraction unavailable; portal remains active",error);}
        }
    }
    private static boolean encoderOutsidePass() {
        // FrontendCommandEncoder exposes this in the supplied 26.3 dump.
        var device=RenderSystem.tryGetDevice();
        return device != null && device.createCommandEncoder() instanceof FrontendCommandEncoder encoder && !encoder.isInRenderPass();
    }
    private static void prepare(LevelTerrainRenderContext ctx) {
        prepares++;
        if (failed || pipeline==null || frameUsed || extracted.isEmpty()) return;
        try {
            if (!encoderOutsidePass()) { skipped++; status="upload skipped: encoder not safe"; return; }
            preparedPipeline = RenderSystem.getCompiledPipelineNullable(pipeline);
            preparedPlasma = false;
            if (preparedPipeline == null) { skipped++; status="stock pipeline unavailable"; return; }
            if (settings.experimentalShader() && !plasmaDrawFailed && !extracted.get(0).preview()) {
                var advanced = PLASMA.getOrCompile();
                if (advanced != null && !advanced.isClosed()) {
                    preparedPipeline = advanced;
                    preparedPlasma = true;
                }
            }
            if (buffer==null) buffer=new StagedVertexBuffer(() -> "Event Horizon V2", RenderType.SMALL_BUFFER_SIZE);
            frameUsed=true;
            var topology=pipeline.getPrimitiveTopology();
            var draw=buffer.appendDraw(pipeline.getVertexFormatBinding(0),topology,
                    topology==PrimitiveTopology.QUADS?RenderSystem.getProjectionType().vertexSorting():null);
            VertexConsumer v=buffer.getVertexBuilder(draw);
            Vec3 camera=ctx.levelState().cameraRenderState.pos;
            preparedCamera=camera;
            if (preparedPlasma) {
                // Dedicated draw-only metadata. Same DynamicTransforms layout as stock position_color.
                // Time is wrapped to keep float precision after long sessions.
                float seconds = Math.floorMod(System.nanoTime(), 256_000_000_000L) / 1_000_000_000f;
                PLASMA_PARAMS.identity().m00(settings.quality().ordinal()+1)
                        .m11(extracted.size()==1 && extracted.get(0).preview() ? 5f : 1f)
                        .m30(wrap256(camera.x)).m31(wrap256(camera.y)).m32(wrap256(camera.z)).m33(seconds);
            }
            for(Column c:extracted) mesh(v,c,camera);
            // After the visible geometry ends, retain a valid zero-area draw so the
            // world-camera capture and depth snapshot survive through the entire fade.
            // Never depend on an empty staged draw for the late composite.
            for(int i=0;i<4;i++)v.addVertex(0f,0f,-1f).setColor(0,0,0,0);
            buffer.upload();
            uploads++;
            prepared=draw;
            status="uploaded; awaiting draw hook";
        } catch (RuntimeException e) { fail("buffer preparation",e); }
    }
    /** Late composite uses the same view and projection as the world, not a cinematic camera. */
    public static void renderCinematic(net.minecraft.client.renderer.GameRenderer renderer) {
        EclipseView snapshot=eclipseView;
        eclipseView=null; // consume once; never retain a world projection into the next frame
        Minecraft mc=Minecraft.getInstance();
        if(snapshot==null || settings==null || !settings.cinematicBlackout() || settings.mode()==RenderSettings.Mode.VANILLA
                || mc.player==null || mc.level==null || mc.gui.screen()!=null || mc.gui.overlay()!=null) return;
        Column c=snapshot.column();
        Vec3 camera=snapshot.camera();
        int sides=settings.quality().sides;
        double x=c.x()-camera.x,y=c.y()-camera.y,z=c.z()-camera.z;
        if(x*x+z*z>256*256)sides=Math.min(sides,24);
        if(x*x+z*z>512*512)sides=Math.min(sides,12);
        CINEMATIC.render(renderer,new RiftVisuals.Frame(c.age(),c.charge(),c.height(),1,sides,c.mainRadius()),
                x,y,z,snapshot.view(),snapshot.projection(),settings.realisticPortal(),camera.y,snapshot.terrain(),settings.depthAwareEclipse());
    }
    private static void captureEclipse(Matrix4f view,GpuBufferSlice projection){
        if(settings==null || !settings.cinematicBlackout() || preparedCamera==null || projection==null)return;
        Column selected=null;
        double closest=560.0*560.0;
        for(Column c:extracted){
            if(c.preview() || CinematicBlackout.opacity(c.age(),c.charge())<=0)continue;
            double dx=c.x()-preparedCamera.x,dz=c.z()-preparedCamera.z,d=dx*dx+dz*dz;
            if(d<=closest){closest=d;selected=c;}
        }
        if(selected!=null)eclipseView=new EclipseView(selected,preparedCamera,view,projection,
                terrainSnapshot!=null&&terrainSnapshot.matches(selected.x(),selected.z())?terrainSnapshot:null);
    }
    static boolean cameraShakeEnabled(){return settings!=null&&settings.cameraShake()&&!com.example.orbitalcannon.RiftArmor.fullSet(Minecraft.getInstance().player);}
    public static boolean blackoutVisible(){return CINEMATIC.visible();}
    /** Gate only presentation, not game options or player input. A failed
     * compositor or world transition cannot leave the vanilla HUD hidden. */
    public static boolean suppressVanillaHud(){
        if(!realStrike()||!CINEMATIC.visible()||Minecraft.getInstance().level!=lastWorld)return false;
        Column c=extracted.get(0);
        return CinematicBlackout.opacity(c.age(),c.charge())>.78;
    }
    private static float wrap256(double value) {
        return (float)(value - Math.floor(value / 256.0) * 256.0);
    }
    private static void mesh(VertexConsumer v,Column c,Vec3 camera) {
        double x=c.x()-camera.x,y=c.y()-camera.y,z=c.z()-camera.z;
        if(c.preview()){
            TargetReticle.mesh((vx,vy,vz,r,g,b,a)->v.addVertex((float)vx,(float)vy,(float)vz).setColor(r,g,b,a),
                    x,y,z,c.age(),TargetHudState.target()!=null);
            return;
        }
        int sides=settings.quality().sides;
        // Only cosmetic LOD; leave the shared GPU lifecycle untouched.
        if (!c.preview() && x*x+z*z>256*256) sides=Math.min(sides,24);
        if (!c.preview() && x*x+z*z>512*512) sides=Math.min(sides,12);
        if(StrikeTimeline.silent(c.age(),c.charge()))return;
        float visibility=(float)StrikeTimeline.visibility(c.age(),c.charge());
        RealisticRift.mesh((vx,vy,vz,r,g,b,a) -> v.addVertex((float)vx,(float)vy,(float)vz).setColor(r,g,b,a*visibility),
                RiftVisuals.visualFrame(new RiftVisuals.Frame(c.age(),c.charge(),c.height(),c.preview()?.19:1.0,sides,c.mainRadius())),x,y,z,true,c.preview());
    }
    public static String hudPhase() {
        if(extracted.isEmpty()) return "IDLE | "+settings.quality();
        Column c=extracted.get(0);
        return (c.preview()?"PREVIEW | ":"STRIKE | ")+RiftVisuals.phase(c.age(),c.charge())+" | "+settings.quality();
    }
    public static boolean active() { return !extracted.isEmpty(); }
    public static boolean realStrike() { return !extracted.isEmpty() && !extracted.get(0).preview(); }
    public static double progress() { return extracted.isEmpty()?0:Math.max(0,Math.min(1,extracted.get(0).age()/extracted.get(0).charge())); }
    public static int impactTint() {
        if(!realStrike())return 0;
        var c=extracted.get(0);double d=c.age()-c.charge();
        return d>=0&&d<14?(int)(65*Math.pow(1-d/14,2)):0;
    }
    public static void draw(RenderPass pass) {
        hooks++;
        if (failed || prepared==null || drawnThisFrame) return;
        try {
            var compiled=preparedPipeline;
            var info=buffer.getExecuteInfo(prepared);
            if(compiled==null || compiled.isClosed() || info==null) { status="draw unavailable"; skipped++; return; }
            // Same dynamic-transform allocation as the Fabric 26.3 example. No staged uploads here.
            Matrix4f worldView=RenderSystem.getModelViewMatrixCopy();
            GpuBufferSlice worldProjection=RenderSystem.getProjectionMatrixBuffer();
            var transforms=RenderSystem.getDynamicUniforms().writeTransform(worldView,WHITE,ZERO,preparedPlasma?PLASMA_PARAMS:IDENTITY);
            pass.pushDebugGroup(() -> "Event Horizon V2");
            try {
                pass.setPipeline(compiled);
                RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("DynamicTransforms",transforms);
                pass.setVertexBuffer(0,info.vertexBuffer().slice());
                pass.setIndexBuffer(info.indexBuffer(),info.indexType());
                pass.drawIndexed(info.indexCount(),1,info.firstIndex(),info.baseVertex(),0);
                drawnThisFrame=true;
                captureEclipse(worldView,worldProjection);
                draws++;
                lastDraw=System.nanoTime();
                if (preparedPlasma) { plasmaDraws++; status="RIFT shader draw submitted"; }
                else { stockDraws++; status=settings.experimentalShader()?"STOCK fallback draw":"STOCK draw submitted"; }
            } finally { pass.popDebugGroup(); }
        } catch (RuntimeException e) {
            if (preparedPlasma) {
                plasmaDrawFailed = true;
                drawnThisFrame = true;
                PLASMA.disableAfterDrawFailure();
                status = "plasma draw failed; stock next frame";
                LOG.error("Optional plasma draw failed; reverting to stock next frame",e);
            } else fail("GPU draw",e);
        }
    }
    private static void endFrame() {
        prepared=null;
        preparedPipeline=null;
        preparedPlasma=false;
        drawnThisFrame=false;
        if(frameUsed && buffer!=null) {
            try { buffer.endFrame(); }
            catch(RuntimeException e) { fail("frame cleanup",e); }
        }
        frameUsed=false;
    }
    public static void close() {
        eclipseView=null;preparedCamera=null;terrainBuilder=null;terrainSnapshot=null;
        CINEMATIC.close();
        if(buffer!=null) { buffer.close(); buffer=null; }
        PLASMA.close();
        prepared=null;
        preparedPipeline=null;
        preparedPlasma=false;
        plasmaDrawFailed=false;
    }
    private static void fail(String phase,RuntimeException e) {
        failed=true;
        prepared=null;
        status="disabled: "+phase;
        LOG.error("GPU overlay disabled at {}; server audio and strike mechanics remain",phase,e);
    }
    private static void report(long now) {
        if(now-lastReport<3_000_000_000L) return;
        lastReport=now;
        if(!extracted.isEmpty() && now-lastDraw>3_000_000_000L && !failed && uploads>0) {
            LOG.warn("GPU requested but no recent draw; classic transparency hook may be bypassed. Check renderer compatibility; no legacy display entities are spawned.");
        }
        LOG.info("mode={} status={} extracts={} prepares={} uploads={} hooks={} draws={} skips={} activeColumns={} sodium={} iris={} shader={} plasmaDraws={} stockDraws={}",
                settings.mode(),status,extractions,prepares,uploads,hooks,draws,skipped,extracted.size(),sodium,iris,shaderStatus(),plasmaDraws,stockDraws);
    }
    public static String hudLine() { return "RIFT "+(settings==null?"":settings.mode())+" | "+status; }
    private static String shaderStatus() {
        return settings==null || !settings.experimentalShader() ? "off" : PLASMA.status();
    }
    public static String hudShader() { return "GLSL "+shaderStatus()+" | P "+plasmaDraws+" S "+stockDraws; }
    public static String hudCounts() { return "Prep "+prepares+" | Upload "+uploads+" | Hook "+hooks+" | Draw "+draws; }
}
