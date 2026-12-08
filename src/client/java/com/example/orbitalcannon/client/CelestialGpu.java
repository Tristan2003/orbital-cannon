package com.example.orbitalcannon.client;

import com.example.orbitalcannon.network.CelestialVisualPayload;
import com.example.orbitalcannon.network.CelestialBoltPayload;
import com.example.orbitalcannon.network.AegisStatePayload;
import com.example.orbitalcannon.network.DivineVisualPayload;
import com.example.orbitalcannon.OrbitalCannonMod;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.renderpearl.frontend.FrontendCommandEncoder;
import net.fabricmc.fabric.api.client.rendering.v1.level.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.slf4j.LoggerFactory;
import java.util.*;

/** Independent bounded GPU world mesh. Never touches flagship capture or server gameplay. */
public final class CelestialGpu {
    private static final org.slf4j.Logger LOG=LoggerFactory.getLogger("OrbitalCannon/CelestialGPU");
    private static final Matrix4f IDENTITY=new Matrix4f();
    private static final Matrix4f SHADER_PARAMS=new Matrix4f();
    private static final CelestialShader SHADER=new CelestialShader();
    private static final CelestialRefraction REFRACTION=new CelestialRefraction();
    private static final CelestialVolumeRenderer VOLUME=new CelestialVolumeRenderer();
    private static final CelestialDepthSnapshot DEPTH=new CelestialDepthSnapshot();
    private static Matrix4f lensView;
    private static com.mojang.renderpearl.api.buffers.GpuBufferSlice lensProjection;
    private static boolean shaderDrawFailed,customGlow;
    private static Vec3 preparedCamera;
    private static CelestialOptics.Lens edenLens;
    private static int quality;
    private static final Vector4f WHITE=new Vector4f(1,1,1,1);
    private static final Vector3f ZERO=new Vector3f();
    private record Cast(ClientLevel world,int kind,int age,int anchorId,Vec3 center,long time){}
    private record Bolt(ClientLevel world,Vec3 from,Vec3 to,long time){}
    private record Frame(int kind,double age,Vec3 center,int sides){}
    private static final Map<Integer,Cast> casts=new LinkedHashMap<>();
    private static final List<Bolt> bolts=new ArrayList<>();
    private static List<Frame> frames=List.of();
    private static List<Bolt> rays=List.of();
    private record WardState(ClientLevel world,int id,long updated,long opened,long hit){}
    private record WardFrame(Vec3 center,Vec3 right,Vec3 up,Vec3 forward,double opening,double strength,double flash){}
    private static final Map<Integer,WardState> wards=new LinkedHashMap<>();
    private static List<WardFrame> shields=List.of();
    private record DivineState(ClientLevel world,int kind,Vec3 from,Vec3 to,int ownerId,long received,long began){}
    private record DivineFrame(int kind,Vec3 center,Vec3 right,Vec3 up,Vec3 forward,double age,int detail){}
    private static final Map<Integer,DivineState> divine=new LinkedHashMap<>();
    private static List<DivineFrame> divineFrames=List.of();
    private static RenderPipeline glow,dark;
    private static CompiledRenderPipeline glowCompiled,darkCompiled;
    private static StagedVertexBuffer buffer;
    private static StagedVertexBuffer.Draw glowDraw,darkDraw;
    private static boolean failed,used,drawn,reported;
    private static int sides=24;
    private static long extractedTime;
    private CelestialGpu(){}
    static void initialize(RenderSettings settings){
        if(settings.mode()==RenderSettings.Mode.VANILLA){LOG.warn("VANILLA mode disables GPU-only celestial weapon visuals");return;}
        quality=settings.quality().ordinal()+1;
        sides=Math.min(40,settings.quality().sides);
        try{
            glow=register("celestial_glow",new BlendFunction(BlendFactor.SRC_ALPHA,BlendFactor.ONE));
            dark=register("celestial_core",new BlendFunction(BlendFactor.SRC_ALPHA,BlendFactor.ONE_MINUS_SRC_ALPHA));
        }catch(RuntimeException e){fail(e);}
        LevelExtractionEvents.END_EXTRACTION.register(CelestialGpu::extract);
        LevelRenderEvents.BEFORE_RENDER_PASS.register(CelestialGpu::prepare);
        LevelRenderEvents.END_MAIN.register(ctx->{
            try{
                // Refraction is a world pass, before hand/HUD; never compete with flagship eclipse.
                if(!failed&&lensView!=null&&lensProjection!=null&&preparedCamera!=null&&!GpuProbe.realStrike()){
                    var fields=new ArrayList<CelestialOptics.Lens>();
                    for(Frame f:frames)CelestialOptics.collect(fields,f.kind(),f.age(),
                            f.center().x-preparedCamera.x,f.center().y-preparedCamera.y,f.center().z-preparedCamera.z);
                    for(DivineFrame f:divineFrames){
                        if(f.kind()!=2&&f.kind()!=3)continue;
                        Vec3 p=f.center().subtract(preparedCamera);
                        double t=f.kind()==2?1:Math.max(0,1-f.age()/11.);
                        fields.add(new CelestialOptics.Lens(p.x,p.y,p.z,f.kind()==2?.34:.25+f.age()*.075,.65*t));
                    }
                    if(edenLens!=null)fields.add(edenLens);
                    var lenses=CelestialOptics.bounded(fields,quality);
                    var volumes=new ArrayList<CelestialVolumes.Field>();
                    for(Frame f:frames)CelestialVolumes.collect(volumes,f.kind(),f.age(),
                            f.center().x-preparedCamera.x,f.center().y-preparedCamera.y,f.center().z-preparedCamera.z);
                    var boundedVolumes=CelestialVolumes.bounded(volumes,quality);
                    if(!lenses.isEmpty()||!boundedVolumes.isEmpty()){
                        var depth=DEPTH.capture(ctx.gameRenderer());
                        if(depth!=null){
                            REFRACTION.render(ctx.gameRenderer(),lensView,lensProjection,lenses,depth);
                            VOLUME.render(ctx.gameRenderer(),lensView,lensProjection,boundedVolumes,quality,depth);
                        }
                    }
                }
            }finally{endFrame();}
        });
    }
    private static RenderPipeline register(String name,BlendFunction blend){
        return RenderPipelines.register(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("orbitalcannon","pipeline/"+name))
            .withPrimitiveTopology(PrimitiveTopology.QUADS).withCull(false)
            .withColorTargetState(new ColorTargetState(blend))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL,false)).build());
    }
    private static Vec3 pos(int x,int y,int z){return new Vec3(x/32.,y/32.,z/32.);}
    static void receive(CelestialVisualPayload p,ClientLevel world){
        if(glow==null||failed||world==null||p.kind()<0||p.kind()>3||p.age()<0||p.age()>240)return;
        var store=casts;
        Cast old=store.get(p.id());
        if(old!=null&&old.world()==world&&p.age()<old.age())return;
        if(old==null&&store.size()>=16)store.remove(store.keySet().iterator().next());
        Vec3 center=pos(p.x(),p.y(),p.z());
        store.put(p.id(),new Cast(world,p.kind(),p.age(),p.anchorId(),center,System.nanoTime()));
    }
    static void receive(CelestialBoltPayload p,ClientLevel world){
        if(glow==null||failed||world==null)return;
        Vec3 from=pos(p.ax(),p.ay(),p.az()),to=pos(p.bx(),p.by(),p.bz());
        if(from.distanceToSqr(to)>64.*64.)return;
        if(bolts.size()>=64)bolts.remove(0);
        bolts.add(new Bolt(world,from,to,System.nanoTime()));
    }
    static void receive(DivineVisualPayload p,ClientLevel world){
        if(world==null||failed||glow==null||p.kind()>DivineVisualPayload.CANCEL)return;
        if(p.kind()==DivineVisualPayload.CANCEL){divine.remove(p.id());return;}
        Vec3 from=pos(p.ax(),p.ay(),p.az()),to=pos(p.bx(),p.by(),p.bz());
        if(from.distanceToSqr(to)>64.*64.)return;
        long now=System.nanoTime();
        DivineState old=divine.get(p.id());
        if(old==null&&divine.size()>=48)divine.remove(divine.keySet().iterator().next());
        long began=old!=null&&old.world()==world&&old.kind()==p.kind()?old.began():now;
        divine.put(p.id(),new DivineState(world,p.kind(),from,to,p.ownerId(),now,began));
    }
    private static void extractDivine(ClientLevel level,float partial,long now){
        divine.values().removeIf(s->s.world()!=level||ticks(now,s.received())>
            switch(s.kind()){case 0->9;case 1->14;case 2->6;default->11;});
        var next=new ArrayList<DivineFrame>();
        for(DivineState s:divine.values()){
            double elapsed=ticks(now,s.received()),age=ticks(now,s.began());
            Vec3 dir=s.to().subtract(s.from()).normalize();
            if(dir.lengthSqr()<.0001)dir=new Vec3(0,0,1);
            Vec3 center=s.kind()==2?s.from().lerp(s.to(),Math.min(1,elapsed)):
                s.kind()==3?s.to():s.from();
            // Track the exact attacking player every extraction, including vertical aim.
            // Other attack types keep their original world-space trajectories.
            if(s.kind()==DivineVisualPayload.SCYTHE&&s.ownerId()!=0&&level.getEntity(s.ownerId()) instanceof net.minecraft.world.entity.player.Player player&&player.isAlive()){
                dir=player.getViewVector(partial).normalize();
                double yaw=Math.toRadians(player.getViewYRot(partial));
                if(Math.hypot(dir.x,dir.z)<.0001)dir=new Vec3(-Math.sin(yaw)*.0001,dir.y,Math.cos(yaw)*.0001).normalize();
                center=player.getEyePosition(partial);
            }
            // Right/up/forward form a local aim frame; no flattening of pitch.
            double[] basis=DivineAimFrame.basis(dir.x,dir.y,dir.z);
            Vec3 right=new Vec3(basis[0],basis[1],basis[2]);
            Vec3 up=new Vec3(basis[3],basis[4],basis[5]);
            dir=new Vec3(basis[6],basis[7],basis[8]);
            if(s.kind()==DivineVisualPayload.SCYTHE&&s.ownerId()!=0&&level.getEntity(s.ownerId()) instanceof net.minecraft.world.entity.player.Player player&&player.isAlive())
                center=center.add(up.scale(-.5));
            next.add(new DivineFrame(s.kind(),center,right,up,dir,age,sides));
        }
        divineFrames=List.copyOf(next);
    }
    private static CelestialMesh.Sink divineSink(CelestialMesh.Sink sink,DivineFrame f,Vec3 camera){
        Vec3 origin=f.center().subtract(camera);
        return (u,v,d,r,g,b,a)->sink.vertex(
            origin.x+f.right().x*u+f.up().x*v+f.forward().x*d,
            origin.y+f.right().y*u+f.up().y*v+f.forward().y*d,
            origin.z+f.right().z*u+f.up().z*v+f.forward().z*d,r,g,b,a);
    }
    static void receive(AegisStatePayload p,ClientLevel world){
        if(world==null||glow==null||failed||p.event()<0||p.event()>3||p.active()<0||p.active()>1)return;
        if(p.event()==AegisStatePayload.CLOSE||p.active()==0){wards.remove(p.entityId());return;}
        long now=System.nanoTime();
        WardState old=wards.get(p.entityId());
        boolean fresh=old==null||old.world()!=world||p.event()==AegisStatePayload.OPEN;
        if(old==null&&wards.size()>=32)wards.remove(wards.keySet().iterator().next());
        long opened=fresh?now:old.opened(),hit=p.event()==AegisStatePayload.HIT?now:fresh?0:old.hit();
        wards.put(p.entityId(),new WardState(world,p.entityId(),now,opened,hit));
    }
    private static boolean edenWard(net.minecraft.world.item.ItemStack stack){return com.example.orbitalcannon.EdenAppleItem.isApple(stack)&&com.example.orbitalcannon.EdenAppleItem.mode(stack)==com.example.orbitalcannon.EdenMode.AEGIS;}
    private static void extractShields(ClientLevel level,float partial,long now){
        // Remote stale-state guard is deliberately separate from the ward lifetime.
        // Keep the local ward across lag while sneak and held-item state remain valid.
        var local=Minecraft.getInstance().player;
        wards.values().removeIf(w->w.world()!=level||(local==null||w.id()!=local.getId())&&ticks(now,w.updated())>60);
        var next=new ArrayList<WardFrame>();
        var mc=Minecraft.getInstance();
        for(WardState w:wards.values()){
            var entity=level.getEntity(w.id());
            if(!(entity instanceof net.minecraft.world.entity.player.Player player)||!player.isAlive()||player.isSpectator())continue;
            if(!player.isShiftKeyDown()||
                (!edenWard(player.getMainHandItem())&&!edenWard(player.getOffhandItem())))continue;
            // Pose is evaluated once per extracted render frame from the same
            // entity interpolation as normal movement. No stale coordinate snapshots.
            Vec3 forward=player.getViewVector(partial).normalize();
            double yaw=Math.toRadians(player.getViewYRot(partial));
            Vec3 right=new Vec3(Math.cos(yaw),0,Math.sin(yaw));
            Vec3 up=forward.cross(right).normalize();
            if(up.lengthSqr()<.0001)continue;
            Vec3 center=player.getEyePosition(partial).add(forward.scale(1.25)).add(up.scale(-.16));
            double opening=Math.min(1,ticks(now,w.opened())/3.);
            double flash=w.hit()==0?0:Math.exp(-ticks(now,w.hit())*.6);
            next.add(new WardFrame(center,right,up,forward,opening,1.,flash));
        }
        shields=List.copyOf(next);
    }
    private static double ticks(long now,long then){return Math.max(0,(now-then)/50_000_000.);}
    private static void extract(LevelExtractionContext ctx){
        lensView=null;lensProjection=null;edenLens=null;
        long now=System.nanoTime();extractedTime=now;
        casts.values().removeIf(s->s.world()!=ctx.level()||ticks(now,s.time())>(s.kind()==0&&s.age()>=24?19:10));
        bolts.removeIf(b->b.world()!=ctx.level()||ticks(now,b.time())>7);
        float partial=Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        List<Frame> next=new ArrayList<>();
        for(Cast s:casts.values()){
            double dt=ticks(now,s.time()),age=s.age()+dt;
            // Impact begins only on authoritative tick-24 snapshot.
            if(s.kind()==0&&s.age()<24)age=Math.min(23.99,age);
            if(s.kind()==1&&age>120||s.kind()==2&&age>=60||s.kind()==3&&age>=240)continue;
            Vec3 center=anchor(s,partial);
            if(center!=null)next.add(new Frame(s.kind(),age,center,sides));
        }
        frames=List.copyOf(next);rays=List.copyOf(bolts);
        extractShields(ctx.level(),partial,now);
        extractDivine(ctx.level(),partial,now);
    }
    private static Vec3 anchor(Cast s,float partial){
        if(s.anchorId()==0)return s.center();
        // Local and remote entities use the exact same interpolated position as
        // the normal entity renderer. Never blend two stale server snapshots.
        var entity=s.world().getEntity(s.anchorId());
        if(entity==null||!entity.isAlive())return null;
        return entity.getPosition(partial);
    }
    private static CelestialOptics.Lens heldEdenLens(){
        var mc=Minecraft.getInstance();
        if(!RelicPreferences.edenLensing()||mc.player==null||mc.level==null||!mc.player.isAlive()||mc.player.isSpectator()
                ||!mc.options.getCameraType().isFirstPerson()||GpuProbe.realStrike()||GpuProbe.blackoutVisible())return null;
        var stack=mc.player.getMainHandItem();
        if(!com.example.orbitalcannon.EdenAppleItem.isApple(stack))return null;
        float partial=mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        var mode=com.example.orbitalcannon.EdenAppleItem.mode(stack);
        boolean using=mc.player.isUsingItem();
        boolean left=mc.player.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT;
        var animated=EdenAnimatedLens.current(mc,mode.ordinal());
        double bob=animated==null?.018*Math.sin(extractedTime/1e9*Math.PI):animated.bob();
        double scale=animated==null?1:animated.scale();
        var p=EdenLensPose.relative(Math.toRadians(mc.player.getViewYRot(partial)),Math.toRadians(mc.player.getViewXRot(partial)),left,using,bob);
        return new CelestialOptics.Lens(p.x(),p.y(),p.z(),p.radius()*scale,EdenVisualStyle.lensStrength(mode,using,mc.player.isShiftKeyDown()));
    }
    private static void prepare(LevelTerrainRenderContext ctx){
        if(failed||glow==null||dark==null||used)return;
        edenLens=heldEdenLens();
        if(edenLens==null&&frames.isEmpty()&&rays.isEmpty()&&shields.isEmpty()&&divineFrames.isEmpty())return;
        try{
            var device=RenderSystem.tryGetDevice();
            if(device==null||!(device.createCommandEncoder() instanceof FrontendCommandEncoder encoder)||encoder.isInRenderPass())return;
            glowCompiled=RenderSystem.getCompiledPipelineNullable(glow);
            darkCompiled=RenderSystem.getCompiledPipelineNullable(dark);
            if(glowCompiled==null||darkCompiled==null||glowCompiled.isClosed()||darkCompiled.isClosed())return;
            customGlow=false;
            if(!shaderDrawFailed){
                var advanced=SHADER.getOrCompile();
                if(advanced!=null&&!advanced.isClosed()){glowCompiled=advanced;customGlow=true;}
            }
            if(buffer==null)buffer=new StagedVertexBuffer(()->"Event Horizon celestial arsenal",RenderType.SMALL_BUFFER_SIZE);
            used=true;
            darkDraw=buffer.appendDraw(dark.getVertexFormatBinding(0),PrimitiveTopology.QUADS,RenderSystem.getProjectionType().vertexSorting());
            var dv=buffer.getVertexBuilder(darkDraw);
            Vec3 camera=ctx.levelState().cameraRenderState.pos;
            preparedCamera=camera;
            // One camera-relative snapshot for meshes, lensing and volumes.
            // Cull distant effects and choose mesh detail once per cast.
            var visible=new ArrayList<Frame>();
            for(Frame f:frames){
                double distance=f.center().distanceToSqr(camera);
                if(distance<=160.*160.)visible.add(new Frame(f.kind(),f.age(),f.center(),CelestialPerformance.sides(sides,distance)));
            }
            frames=List.copyOf(visible);
            rays=rays.stream().filter(b->Math.min(b.from().distanceToSqr(camera),b.to().distanceToSqr(camera))<=144.*144.).toList();
            divineFrames=divineFrames.stream().filter(f->f.center().distanceToSqr(camera)<=128.*128.).map(f->
                new DivineFrame(f.kind(),f.center(),f.right(),f.up(),f.forward(),f.age(),CelestialPerformance.sides(sides,f.center().distanceToSqr(camera)))).toList();
            CelestialMesh.Sink shadow=(x,y,z,r,g,b,a)->dv.addVertex((float)x,(float)y,(float)z).setColor(r,g,b,a);
            for(Frame f:frames)CelestialMesh.shadow(shadow,f.kind(),f.age(),f.center().x-camera.x,f.center().y-camera.y,f.center().z-camera.z,f.sides());
            for(DivineFrame f:divineFrames)CelestialMesh.divineShadow(divineSink(shadow,f,camera),f.kind(),f.age());
            for(int i=0;i<4;i++)shadow.vertex(0,0,-1,0,0,0,0);
            glowDraw=buffer.appendDraw(glow.getVertexFormatBinding(0),PrimitiveTopology.QUADS,RenderSystem.getProjectionType().vertexSorting());
            var gv=buffer.getVertexBuilder(glowDraw);
            CelestialMesh.Sink light=(x,y,z,r,g,b,a)->gv.addVertex((float)x,(float)y,(float)z).setColor(r,g,b,a);
            for(Frame f:frames)CelestialMesh.mesh(light,f.kind(),f.age(),f.center().x-camera.x,f.center().y-camera.y,f.center().z-camera.z,f.sides());
            for(Bolt b:rays)CelestialMesh.bolt(light,b.from().x-camera.x,b.from().y-camera.y,b.from().z-camera.z,
                    b.to().x-camera.x,b.to().y-camera.y,b.to().z-camera.z,ticks(extractedTime,b.time()));
            for(DivineFrame f:divineFrames)CelestialMesh.divine(divineSink(light,f,camera),f.kind(),f.age(),f.detail());
            for(WardFrame w:shields){
                if(w.center().distanceToSqr(camera)>96.*96.)continue;
                Vec3 origin=w.center().subtract(camera);
                CelestialMesh.Sink ward=(u,v,d,r,g,b,a)->light.vertex(
                    origin.x+w.right().x*u+w.up().x*v+w.forward().x*d,
                    origin.y+w.right().y*u+w.up().y*v+w.forward().y*d,
                    origin.z+w.right().z*u+w.up().z*v+w.forward().z*d,r,g,b,a);
                CelestialMesh.aegis(ward,w.opening(),w.strength(),w.flash());
            }
            for(int i=0;i<4;i++)light.vertex(0,0,-1,0,0,0,0);
            buffer.upload();
        }catch(RuntimeException e){fail(e);}
    }
    public static void draw(RenderPass pass){
        if(failed||drawn||glowDraw==null||darkDraw==null)return;
        drawn=true;
        try{
            var view=RenderSystem.getModelViewMatrixCopy();
            lensView=view;lensProjection=RenderSystem.getProjectionMatrixBuffer();
            var transforms=RenderSystem.getDynamicUniforms().writeTransform(view,WHITE,ZERO,IDENTITY);
            submit(pass,darkCompiled,darkDraw,transforms);
            try{
                if(customGlow&&preparedCamera!=null){
                    float seconds=Math.floorMod(System.nanoTime(),256_000_000_000L)/1_000_000_000f;
                    SHADER_PARAMS.identity().m00(quality).m30(wrap(preparedCamera.x)).m31(wrap(preparedCamera.y)).m32(wrap(preparedCamera.z)).m33(seconds);
                    transforms=RenderSystem.getDynamicUniforms().writeTransform(view,WHITE,ZERO,SHADER_PARAMS);
                }
                submit(pass,glowCompiled,glowDraw,transforms);
                if(!reported){reported=true;LOG.info("Celestial GPU mesh submitted; shader={} particle-free",customGlow);}
            }catch(RuntimeException e){
                if(!customGlow)throw e;
                shaderDrawFailed=true;
                LOG.error("Celestial shader draw failed; stock GPU geometry next frame",e);
            }
        }catch(RuntimeException e){fail(e);}
    }
    private static float wrap(double v){return (float)(v-Math.floor(v/256.)*256.);}
    private static void submit(RenderPass pass,CompiledRenderPipeline pipeline,StagedVertexBuffer.Draw draw,
            com.mojang.renderpearl.api.buffers.GpuBufferSlice transforms){
        var info=buffer.getExecuteInfo(draw);
        if(info==null||pipeline==null||pipeline.isClosed())return;
        pass.setPipeline(pipeline);
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("DynamicTransforms",transforms);
        pass.setVertexBuffer(0,info.vertexBuffer().slice());
        pass.setIndexBuffer(info.indexBuffer(),info.indexType());
        pass.drawIndexed(info.indexCount(),1,info.firstIndex(),info.baseVertex(),0);
    }
    private static void endFrame(){
        glowDraw=null;darkDraw=null;drawn=false;lensView=null;lensProjection=null;edenLens=null;
        if(used&&buffer!=null)try{buffer.endFrame();}catch(RuntimeException e){fail(e);}
        used=false;
    }
    public static void close(){
        endFrame();
        if(buffer!=null){buffer.close();buffer=null;}
        VOLUME.close();REFRACTION.close();DEPTH.close();SHADER.close();shaderDrawFailed=false;customGlow=false;preparedCamera=null;
        casts.clear();bolts.clear();wards.clear();divine.clear();divineFrames=List.of();frames=List.of();rays=List.of();shields=List.of();
    }
    private static void fail(RuntimeException e){failed=true;glowDraw=null;darkDraw=null;LOG.error("Celestial GPU disabled; secondary weapon gameplay remains active but visuals unavailable",e);}
}
