package com.example.orbitalcannon.client;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import org.slf4j.LoggerFactory;
import java.util.function.Consumer;

/** Experimental shader-expanded solid weapon. The original item remains unaffected
 * unless the explicit opt-in resource pack is enabled. */
final class GpuScytheRenderer implements NoDataSpecialModelRenderer {
    private static final Identifier SHADER=Identifier.fromNamespaceAndPath("orbitalcannon","core/gpu_scythe");
    private static RenderType type,haloType;
    private static final org.slf4j.Logger LOG=LoggerFactory.getLogger("EventHorizon/GpuScythe");
    private static boolean submitted;
    private static final Path ENABLED=Path.of("config","orbitalcannon-gpu-scythe.enabled");
    static void register(){
        SpecialModelRenderers.ID_MAPPER.put(Identifier.fromNamespaceAndPath("orbitalcannon","gpu_scythe"),Unbaked.CODEC);
        boolean bundled=false;
        try(var stream=GpuScytheRenderer.class.getResourceAsStream("/assets/orbitalcannon/items/void_scythe.json")){
            if(stream!=null)bundled=new String(stream.readAllBytes(),StandardCharsets.UTF_8).contains("\"orbitalcannon:gpu_scythe\"");
        }catch(java.io.IOException e){LOG.warn("Unable to read bundled scythe selection",e);}
        if(!bundled&&!Files.isRegularFile(ENABLED)){LOG.info("GPU scythe disabled (no marker or bundled GPU item)");return;}
        LOG.info("GPU scythe pipeline registration (bundled={}, marker={})",bundled,Files.isRegularFile(ENABLED));
        var pipeline=RenderPipelines.register(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("orbitalcannon","pipeline/gpu_scythe"))
            .withVertexShader(SHADER).withFragmentShader(SHADER)
            .withVertexBinding(0,DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(false)
            .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE,BlendFactor.ZERO)))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL,true)).build());
        type=RenderType.create("event_horizon_gpu_scythe",RenderSetup.builder(pipeline).withForcedSolidModelPhase().createRenderSetup());
        var glowShader=Identifier.fromNamespaceAndPath("orbitalcannon","core/gpu_scythe_halo");
        var glowPipeline=RenderPipelines.register(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("orbitalcannon","pipeline/gpu_scythe_halo"))
            .withVertexShader(glowShader).withFragmentShader(glowShader)
            .withVertexBinding(0,DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS).withCull(false)
            .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA,BlendFactor.ONE)))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL,false)).build());
        haloType=RenderType.create("event_horizon_gpu_scythe_halo",RenderSetup.builder(glowPipeline).withForcedSolidModelPhase().createRenderSetup());
    }
    @Override public void getExtents(Consumer<Vector3fc> out){
        for(int i=0;i<8;i++)out.accept(new Vector3f(((i&1)==0?GpuScytheDesign.MIN_X:GpuScytheDesign.MAX_X)+GpuScytheDesign.PIVOT_X,((i&2)==0?GpuScytheDesign.MIN_Y:GpuScytheDesign.MAX_Y)+GpuScytheDesign.PIVOT_Y,((i&4)==0?GpuScytheDesign.MIN_Z:GpuScytheDesign.MAX_Z)+GpuScytheDesign.PIVOT_Z));
    }
    @Override public void submit(PoseStack pose,SubmitNodeCollector collector,int light,int overlay,boolean foil,int outline){
        if(type==null)return;
        if(!submitted){submitted=true;LOG.info("GPU scythe Revenant geometry submitted ({} vertices)",GpuScytheDesign.vertexCount());}
        final float phase=(float)((System.nanoTime()/1e9)%8.0/8.0);
        collector.submitCustomGeometry(pose,type,(p,b)->{
            for(int[] part:GpuScytheDesign.PIECES)tube(p,b,part[0],part[1],part[2],phase,part[3]);
        });
        // Only the energy rail and reactor have a soft additive shell. No full-screen bloom.
        if(haloType!=null)collector.submitCustomGeometry(pose,haloType,(p,b)->{
            tube(p,b,6,32,8,phase,0);
            tube(p,b,3,12,8,phase,0);
        });
    }
    private static void tube(PoseStack.Pose p,VertexConsumer b,int kind,int rows,int sides,float phase,int collar){
        for(int i=0;i<rows;i++)for(int j=0;j<sides;j++){
            emit(p,b,kind,i/(float)rows,j/(float)sides,phase,collar);
            emit(p,b,kind,(i+1)/(float)rows,j/(float)sides,phase,collar);
            emit(p,b,kind,(i+1)/(float)rows,(j+1)/(float)sides,phase,collar);
            emit(p,b,kind,i/(float)rows,(j+1)/(float)sides,phase,collar);
        }
    }
    private static void emit(PoseStack.Pose p,VertexConsumer b,int kind,float t,float v,float phase,int collar){
        var sample=GpuScytheDesign.sample(kind,t,v,phase,collar);
        float x=sample.x(),y=sample.y(),z=sample.z(),dx=sample.dx(),dy=sample.dy(),dz=sample.dz();
        // Position is only the transformed centerline; direction and extent are encoded
        // separately. Shader computes the actual final radius / shape, not the CPU.
        Vector3f delta=p.pose().transformDirection(dx,dy,dz,new Vector3f());
        float extent=delta.length();
        if(extent>1e-8f)delta.div(extent);else delta.set(0,1,0);
        b.addVertex(p,x+GpuScytheDesign.PIVOT_X,y+GpuScytheDesign.PIVOT_Y,z+GpuScytheDesign.PIVOT_Z).setUv(kind*2+t,extent).setColor(encode(delta.x),encode(delta.y),encode(delta.z),Math.round(phase*255));
    }
    private static int encode(float v){return Math.round(Math.max(0,Math.min(1,v*.5f+.5f))*255);}
    record Unbaked() implements NoDataSpecialModelRenderer.Unbaked{
        static final MapCodec<Unbaked> CODEC=MapCodec.unit(new Unbaked());
        @Override public MapCodec<Unbaked> type(){return CODEC;}
        @Override public GpuScytheRenderer bake(SpecialModelRenderer.BakingContext context){LOG.info("GPU scythe model bake (pipeline ready={})",typeAvailable());return typeAvailable()?new GpuScytheRenderer():null;}
        private static boolean typeAvailable(){return GpuScytheRenderer.type!=null;}
    }
}
