package com.example.orbitalcannon.client;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.*;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;
/** Optional additive shader layer on the same animated root as the polygon. */
final class EdenPlasmaRenderer {
    private static RenderType type;
    private static boolean reported;
    static void register(){
        try{
            var shader=Identifier.fromNamespaceAndPath("orbitalcannon","core/eden_plasma");
            var pipeline=RenderPipelines.register(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath("orbitalcannon","pipeline/eden_plasma"))
                .withVertexShader(shader).withFragmentShader(shader)
                .withVertexBinding(0,DefaultVertexFormat.POSITION_TEX_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.QUADS).withCull(false)
                .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA,BlendFactor.ONE)))
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL,false)).build());
            type=RenderType.create("event_horizon_eden_plasma",RenderSetup.builder(pipeline).withForcedSolidModelPhase().createRenderSetup());
        }catch(RuntimeException e){LoggerFactory.getLogger("EventHorizon/Eden").warn("Plasma pipeline unavailable; polygon retained",e);}
    }
    static RenderType type(){return type;}
    static void emit(PoseStack.Pose pose,VertexConsumer out,int tint,double phase){
        if(!reported){reported=true;LoggerFactory.getLogger("EventHorizon/Eden").info("Eden plasma geometry submitted: {} vertices",EdenPlasmaDesign.vertices());}
        for(int k=0;k<EdenPlasmaDesign.STREAMS;k++)for(int plane=0;plane<2;plane++)for(int i=0;i<EdenPlasmaDesign.SEGMENTS;i++){
            double t=i/(double)EdenPlasmaDesign.SEGMENTS,u=(i+1)/(double)EdenPlasmaDesign.SEGMENTS;
            vertex(pose,out,t,-1,k,plane,phase,tint);vertex(pose,out,u,-1,k,plane,phase,tint);
            vertex(pose,out,u,1,k,plane,phase,tint);vertex(pose,out,t,1,k,plane,phase,tint);
        }
    }
    private static void vertex(PoseStack.Pose pose,VertexConsumer out,double t,double edge,int k,int plane,double phase,int tint){
        var p=EdenPlasmaDesign.point(k,t,edge,plane,phase);
        out.addVertex(pose,p.x(),p.y(),p.z()).setUv((float)t,(float)(edge*.5+.5))
            .setColor((tint>>>16)&255,(tint>>>8)&255,tint&255,Math.round((float)(phase/(Math.PI*2))*255));
    }
    private EdenPlasmaRenderer(){}
}
