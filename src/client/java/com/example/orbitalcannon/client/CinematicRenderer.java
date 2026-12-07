package com.example.orbitalcannon.client;

import com.example.orbitalcannon.StrikeTimeline;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.renderpearl.frontend.FrontendCommandEncoder;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Composites a black backdrop and the actual animated rift geometry AFTER the world and GUI.
 * Replays the rift at its real camera-relative coordinates using the same-frame world matrices.
 * This is an original GPU composite, not a detached camera or a copy of Mishkis' shader. */
final class CinematicRenderer implements AutoCloseable {
    private static final Logger LOG=LoggerFactory.getLogger("OrbitalCannon/Cinematic");
    private static final Matrix4f IDENTITY=new Matrix4f();
    private static final Vector4f WHITE=new Vector4f(1,1,1,1);
    private static final Vector3f ZERO=new Vector3f();
    private RenderPipeline backdrop, effects;
    private final RealisticPortalPipeline realistic = new RealisticPortalPipeline();
    private final SceneResonance scene = new SceneResonance();
    private boolean realisticDrawFailed;
    private StagedVertexBuffer buffer;
    private GpuBuffer projection;
    private boolean disabled, reported;
    private long lastDraw;

    void initialize(){
        try {
            backdrop=register("cinematic_blackout",new BlendFunction(BlendFactor.SRC_ALPHA,BlendFactor.ONE_MINUS_SRC_ALPHA,BlendFactor.ZERO,BlendFactor.ONE));
            effects=register("cinematic_rift",new BlendFunction(BlendFactor.SRC_ALPHA,BlendFactor.ONE,BlendFactor.ZERO,BlendFactor.ONE));
        }catch(RuntimeException e){disable(e);}
    }
    private static RenderPipeline register(String name,BlendFunction blend){
        return RenderPipelines.register(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath("orbitalcannon","pipeline/"+name))
                .withPrimitiveTopology(PrimitiveTopology.QUADS).withCull(false)
                .withColorTargetState(new ColorTargetState(blend))
                .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS,false)).build());
    }
    void captureWorldDepth(GameRenderer renderer,boolean requested){scene.captureWorldDepth(renderer,requested);}
    boolean visible(){return !disabled && lastDraw!=0 && System.nanoTime()-lastDraw<250_000_000L;}
    void render(GameRenderer renderer,RiftVisuals.Frame frame,double x,double y,double z,
                Matrix4f worldView,GpuBufferSlice worldProjection,boolean realisticEnabled,
                double cameraY,ContourTerrain.Snapshot terrain,boolean depthAware){
        double alpha=CinematicBlackout.opacity(frame.age(),frame.charge());
        if(disabled || backdrop==null || effects==null || alpha<=0 || worldProjection==null
                || worldProjection.buffer().isClosed() || worldView==null)return;
        if(depthAware && scene.render(renderer,frame,x,y,z,worldView,worldProjection,alpha,
                Math.max(1,y+cameraY-net.minecraft.client.Minecraft.getInstance().level.getMinY()))){
            lastDraw=System.nanoTime();return;
        }
        // Preserve faint terrain if the depth-aware shader is unavailable; do not hide the scene entirely.
        boolean silent=StrikeTimeline.silent(frame.age(),frame.charge());
        double visibility=StrikeTimeline.visibility(frame.age(),frame.charge());
        final double backdropAlpha=depthAware?alpha*(1-.12*visibility):alpha;
        RiftVisuals.Frame visual=RiftVisuals.visualFrame(frame);
        boolean used=false;
        try{
            var device=RenderSystem.tryGetDevice();
            if(device==null || !(device.createCommandEncoder() instanceof FrontendCommandEncoder encoder) || encoder.isInRenderPass())return;
            var target=renderer.mainRenderTarget();
            if(target.width<=0 || target.height<=0 || target.getColorTextureView()==null || target.getDepthTextureView()==null)return;
            var black=RenderSystem.getCompiledPipelineNullable(backdrop);
            var rift=RenderSystem.getCompiledPipelineNullable(effects);
            if(black==null||rift==null||black.isClosed()||rift.isClosed())return;
            if(buffer==null)buffer=new StagedVertexBuffer(()->"Event Horizon cinematic",RenderType.SMALL_BUFFER_SIZE);
            if(projection==null){
                // Immutable std140 mat4; clip-space positions below use this identity projection.
                ByteBuffer data=ByteBuffer.allocateDirect(RenderSystem.PROJECTION_MATRIX_UBO_SIZE).order(ByteOrder.nativeOrder());
                for(int i=0;i<16;i++)data.putFloat(i%5==0?1f:0f);
                while(data.hasRemaining())data.put((byte)0);
                data.flip();
                projection=device.createBuffer(()->"Event Horizon cinematic projection",GpuBuffer.USAGE_UNIFORM|GpuBuffer.USAGE_COPY_DST,data);
            }
            used=true;
            var bg=buffer.appendDraw(backdrop.getVertexFormatBinding(0),PrimitiveTopology.QUADS,RenderSystem.getProjectionType().vertexSorting());
            var bv=buffer.getVertexBuilder(bg);
            CinematicBlackout.mesh((bx,by,bz,a)->bv.addVertex(bx,by,bz).setColor(0,0,0,Math.round(a*255)),(float)backdropAlpha);
            var mesh=buffer.appendDraw(effects.getVertexFormatBinding(0),PrimitiveTopology.QUADS,RenderSystem.getProjectionType().vertexSorting());
            var v=buffer.getVertexBuilder(mesh);
            // Match the original world draw: no orthographic framing or forced camera.
            RiftVisuals.Sink emissive=(vx,vy,vz,r,g,b,a)->v.addVertex((float)vx,(float)vy,(float)vz).setColor(r,g,b,(float)(a*alpha*visibility));
            com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline portalPipeline=null; // No legacy unoccluded portal in this preset.
            double cx=x,cy=y,cz=z,radius=RealisticRift.radius(visual);
            boolean usePortal=portalPipeline!=null && !portalPipeline.isClosed() && Math.sqrt(cx*cx+cy*cy+cz*cz)>radius*3.5;
            if(!silent){
                RealisticRift.mesh(emissive,visual,x,y,z,!usePortal,false);
                VoidContours.mesh(emissive,visual,x,y,z,cameraY,terrain);
            }
            // Keep one harmless degenerate quad when the portal is the only visible element.
            for(int i=0;i<4;i++)emissive.vertex(x,y,z,0,0,0,0);
            StagedVertexBuffer.Draw portalDraw=null;
            if(usePortal){
                portalDraw=buffer.appendDraw(effects.getVertexFormatBinding(0),PrimitiveTopology.QUADS,RenderSystem.getProjectionType().vertexSorting());
                var pv=buffer.getVertexBuilder(portalDraw);
                RealisticRift.proxy((vx,vy,vz,r,g,b,a)->pv.addVertex((float)vx,(float)vy,(float)vz).setColor(r,g,b,(float)(a*alpha)),frame,x,y,z);
            }
            // Complete ALL uploads before opening our own render pass.
            buffer.upload();
            var bgInfo=buffer.getExecuteInfo(bg);
            var meshInfo=buffer.getExecuteInfo(mesh);
            if(bgInfo==null || meshInfo==null || meshInfo.indexCount()==0)return;
            // Resolve both index buffers outside the pass, even on implementations using auto indices.
            RenderSystem.resizeAllAutoStorageIndexBuffers();
            var bgIndices=bgInfo.indexBuffer();
            var meshIndices=meshInfo.indexBuffer();
            var portalInfo=portalDraw==null?null:buffer.getExecuteInfo(portalDraw);
            var portalIndices=portalInfo==null?null:portalInfo.indexBuffer();
            if(bgIndices==null || meshIndices==null)return;
            var transforms=RenderSystem.getDynamicUniforms().writeTransform(IDENTITY,WHITE,ZERO,IDENTITY);
            var worldTransforms=RenderSystem.getDynamicUniforms().writeTransform(worldView,WHITE,ZERO,IDENTITY);
            var portalParams=new Matrix4f().m00((float)(frame.age()/20.)).m11(frame.sides()>=40?3f:frame.sides()>=24?2f:1f)
                    .m30((float)cx).m31((float)cy).m32((float)cz).m33((float)radius);
            var portalTransforms=usePortal?RenderSystem.getDynamicUniforms().writeTransform(worldView,WHITE,ZERO,portalParams):null;
            var descriptor=RenderPassDescriptor.builder(()->"Event Horizon final cinematic")
                    .withColorAttachment(target.getColorTextureView()).withDepthAttachment(target.getDepthTextureView()).build();
            try(RenderPass pass=encoder.createRenderPass(descriptor)){
                submit(pass,black,bgInfo,bgIndices,transforms,projection.slice());
                submit(pass,rift,meshInfo,meshIndices,worldTransforms,worldProjection);
                if(portalInfo!=null && portalIndices!=null){
                    try{submit(pass,portalPipeline,portalInfo,portalIndices,portalTransforms,worldProjection);}
                    catch(RuntimeException error){realisticDrawFailed=true;LOG.error("Realistic portal draw failed; soft mesh fallback next frame",error);}
                }
            }
            lastDraw=System.nanoTime();
            if(!reported){reported=true;LOG.info("World-anchored eclipse composite submitted; original camera perspective retained");}
        }catch(RuntimeException e){disable(e);}
        finally{if(used && buffer!=null){try{buffer.endFrame();}catch(RuntimeException e){disable(e);}}}
    }
    private void submit(RenderPass pass,CompiledRenderPipeline pipeline,StagedVertexBuffer.ExecuteInfo info,GpuBuffer indices,
                        GpuBufferSlice transforms,GpuBufferSlice projectionSlice){
        pass.setPipeline(pipeline);
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("Projection",projectionSlice);
        pass.setUniform("DynamicTransforms",transforms);
        pass.setVertexBuffer(0,info.vertexBuffer().slice());
        pass.setIndexBuffer(indices,info.indexType());
        pass.drawIndexed(info.indexCount(),1,info.firstIndex(),info.baseVertex(),0);
    }
    private void disable(RuntimeException e){disabled=true;lastDraw=0;LOG.error("Cinematic composite disabled; normal world rendering retained",e);}
    @Override public void close(){
        if(buffer!=null){buffer.close();buffer=null;}
        if(projection!=null){projection.close();projection=null;}
        scene.close();realistic.close();realisticDrawFailed=false;lastDraw=0;reported=false;
    }
}
