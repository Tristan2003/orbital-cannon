package com.example.orbitalcannon.client;

import com.example.orbitalcannon.network.CelestialVisualPayload;
import com.example.orbitalcannon.network.CelestialBoltPayload;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.renderpearl.frontend.FrontendCommandEncoder;
import net.fabricmc.fabric.api.client.rendering.v1.level.*;
import net.minecraft.client.multiplayer.ClientLevel;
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
    private static final Vector4f WHITE=new Vector4f(1,1,1,1);
    private static final Vector3f ZERO=new Vector3f();
    private record Cast(ClientLevel world,int kind,int age,Vec3 center,Vec3 previous,long time){}
    private record Bolt(ClientLevel world,Vec3 from,Vec3 to,long time){}
    private record Frame(int kind,double age,Vec3 center){}
    private static final Map<Integer,Cast> casts=new LinkedHashMap<>();
    private static final List<Bolt> bolts=new ArrayList<>();
    private static List<Frame> frames=List.of();
    private static List<Bolt> rays=List.of();
    private static RenderPipeline glow,dark;
    private static CompiledRenderPipeline glowCompiled,darkCompiled;
    private static StagedVertexBuffer buffer;
    private static StagedVertexBuffer.Draw glowDraw,darkDraw;
    private static boolean failed,used,drawn,reported;
    private static int sides=24;
    private static long extractedTime;
    private CelestialGpu(){}
    static void initialize(RenderSettings settings){
        if(settings.mode()==RenderSettings.Mode.VANILLA)return;
        sides=Math.min(40,settings.quality().sides);
        try{
            glow=register("celestial_glow",new BlendFunction(BlendFactor.SRC_ALPHA,BlendFactor.ONE));
            dark=register("celestial_core",new BlendFunction(BlendFactor.SRC_ALPHA,BlendFactor.ONE_MINUS_SRC_ALPHA));
        }catch(RuntimeException e){fail(e);}
        LevelExtractionEvents.END_EXTRACTION.register(CelestialGpu::extract);
        LevelRenderEvents.BEFORE_RENDER_PASS.register(CelestialGpu::prepare);
        LevelRenderEvents.END_MAIN.register(ctx->endFrame());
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
        Cast old=casts.get(p.id());
        if(old!=null&&old.world()==world&&p.age()<old.age())return;
        if(old==null&&casts.size()>=16)casts.remove(casts.keySet().iterator().next());
        Vec3 center=pos(p.x(),p.y(),p.z());
        casts.put(p.id(),new Cast(world,p.kind(),p.age(),center,old!=null&&old.world()==world?old.center():center,System.nanoTime()));
    }
    static void receive(CelestialBoltPayload p,ClientLevel world){
        if(glow==null||failed||world==null)return;
        Vec3 from=pos(p.ax(),p.ay(),p.az()),to=pos(p.bx(),p.by(),p.bz());
        if(from.distanceToSqr(to)>64.*64.)return;
        if(bolts.size()>=64)bolts.remove(0);
        bolts.add(new Bolt(world,from,to,System.nanoTime()));
    }
    private static double ticks(long now,long then){return Math.max(0,(now-then)/50_000_000.);}
    private static void extract(LevelExtractionContext ctx){
        long now=System.nanoTime();extractedTime=now;
        casts.values().removeIf(s->s.world()!=ctx.level()||ticks(now,s.time())>(s.kind()==0&&s.age()>=24?19:10));
        bolts.removeIf(b->b.world()!=ctx.level()||ticks(now,b.time())>7);
        List<Frame> next=new ArrayList<>();
        for(Cast s:casts.values()){
            double dt=ticks(now,s.time()),age=s.age()+dt;
            // Impact begins only on authoritative tick-24 snapshot.
            if(s.kind()==0&&s.age()<24)age=Math.min(23.99,age);
            if(s.kind()==1&&age>120||s.kind()==2&&age>=60||s.kind()==3&&age>=240)continue;
            next.add(new Frame(s.kind(),age,s.kind()==3||s.kind()==0&&s.age()<24?
                    s.previous().lerp(s.center(),Math.min(1,dt/3.)):s.center()));
        }
        frames=List.copyOf(next);rays=List.copyOf(bolts);
    }
    private static void prepare(LevelTerrainRenderContext ctx){
        if(failed||glow==null||dark==null||used||(frames.isEmpty()&&rays.isEmpty()))return;
        try{
            var device=RenderSystem.tryGetDevice();
            if(device==null||!(device.createCommandEncoder() instanceof FrontendCommandEncoder encoder)||encoder.isInRenderPass())return;
            glowCompiled=RenderSystem.getCompiledPipelineNullable(glow);
            darkCompiled=RenderSystem.getCompiledPipelineNullable(dark);
            if(glowCompiled==null||darkCompiled==null||glowCompiled.isClosed()||darkCompiled.isClosed())return;
            if(buffer==null)buffer=new StagedVertexBuffer(()->"Event Horizon celestial arsenal",RenderType.SMALL_BUFFER_SIZE);
            used=true;
            darkDraw=buffer.appendDraw(dark.getVertexFormatBinding(0),PrimitiveTopology.QUADS,RenderSystem.getProjectionType().vertexSorting());
            var dv=buffer.getVertexBuilder(darkDraw);
            Vec3 camera=ctx.levelState().cameraRenderState.pos;
            CelestialMesh.Sink shadow=(x,y,z,r,g,b,a)->dv.addVertex((float)x,(float)y,(float)z).setColor(r,g,b,a);
            for(Frame f:frames)CelestialMesh.shadow(shadow,f.kind(),f.age(),f.center().x-camera.x,f.center().y-camera.y,f.center().z-camera.z,sides);
            for(int i=0;i<4;i++)shadow.vertex(0,0,-1,0,0,0,0);
            glowDraw=buffer.appendDraw(glow.getVertexFormatBinding(0),PrimitiveTopology.QUADS,RenderSystem.getProjectionType().vertexSorting());
            var gv=buffer.getVertexBuilder(glowDraw);
            CelestialMesh.Sink light=(x,y,z,r,g,b,a)->gv.addVertex((float)x,(float)y,(float)z).setColor(r,g,b,a);
            for(Frame f:frames)CelestialMesh.mesh(light,f.kind(),f.age(),f.center().x-camera.x,f.center().y-camera.y,f.center().z-camera.z,sides);
            for(Bolt b:rays)CelestialMesh.bolt(light,b.from().x-camera.x,b.from().y-camera.y,b.from().z-camera.z,
                    b.to().x-camera.x,b.to().y-camera.y,b.to().z-camera.z,ticks(extractedTime,b.time()));
            for(int i=0;i<4;i++)light.vertex(0,0,-1,0,0,0,0);
            buffer.upload();
        }catch(RuntimeException e){fail(e);}
    }
    public static void draw(RenderPass pass){
        if(failed||drawn||glowDraw==null||darkDraw==null)return;
        drawn=true;
        try{
            var transforms=RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(),WHITE,ZERO,IDENTITY);
            submit(pass,darkCompiled,darkDraw,transforms);
            submit(pass,glowCompiled,glowDraw,transforms);
            if(!reported){reported=true;LOG.info("Celestial GPU mesh submitted; particle fallback retained");}
        }catch(RuntimeException e){fail(e);}
    }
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
        glowDraw=null;darkDraw=null;drawn=false;
        if(used&&buffer!=null)try{buffer.endFrame();}catch(RuntimeException e){fail(e);}
        used=false;
    }
    public static void close(){
        endFrame();
        if(buffer!=null){buffer.close();buffer=null;}
        casts.clear();bolts.clear();frames=List.of();rays=List.of();
    }
    private static void fail(RuntimeException e){failed=true;glowDraw=null;darkDraw=null;LOG.error("Celestial GPU disabled; particle fallback remains",e);}
}
