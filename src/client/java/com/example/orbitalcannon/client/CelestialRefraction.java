package com.example.orbitalcannon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.renderpearl.api.textures.*;
import com.mojang.renderpearl.frontend.FrontendCommandEncoder;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/** Optional pre-HUD scene refraction. Copies once, draws bounded screen proxies,
 * and never reads an attachment while it is bound for writing. */
final class CelestialRefraction implements AutoCloseable {
    private static final org.slf4j.Logger LOG=LoggerFactory.getLogger("OrbitalCannon/CelestialRefraction");
    private static final Identifier SHADER=Identifier.fromNamespaceAndPath("orbitalcannon","core/celestial_refraction");
    private static final Vector4f WHITE=new Vector4f(1,1,1,1);
    private static final Vector3f ZERO=new Vector3f();
    private static final Matrix4f IDENTITY=new Matrix4f();
    private RenderPipeline definition;
    private CompiledRenderPipeline compiled;
    private GpuFormat format;
    private GpuTexture colorCopy,depthCopy;
    private GpuTextureView colorView,depthView;
    private GpuSampler nearest;
    private StagedVertexBuffer buffer;
    private boolean failed,reported,warned;
    private boolean compile(GpuFormat targetFormat)throws IOException{
        if(compiled!=null&&!compiled.isClosed()&&format==targetFormat)return true;
        var bindings=BindGroupLayout.builder()
                .withUniform("SceneColor",UniformType.COMBINED_IMAGE_SAMPLER)
                .withUniform("SceneDepth",UniformType.COMBINED_IMAGE_SAMPLER).build();
        var candidate=RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath("orbitalcannon","pipeline/celestial_refraction"))
                .withVertexShader(SHADER).withFragmentShader(SHADER).withBindGroupLayout(bindings)
                .withPrimitiveTopology(PrimitiveTopology.QUADS).withCull(false)
                .withColorTargetState(new ColorTargetState(Optional.of(new BlendFunction(BlendFactor.SRC_ALPHA,BlendFactor.ONE_MINUS_SRC_ALPHA,BlendFactor.ZERO,BlendFactor.ONE)),targetFormat,ColorTargetState.WRITE_ALL))
                .withDepthStencilState(Optional.empty()).build();
        CompiledRenderPipeline replacement;
        try(ShaderSource source=new Source()){
            var pending=RenderSystem.getDevice().compilePipeline(candidate,source,Runnable::run).join();
            if(pending==null||pending==CompiledRenderPipeline.Pending.NULL)throw new IllegalStateException("No pending celestial optical pipeline");
            replacement=pending.finishCompile();
            if(replacement==null||replacement.isClosed())throw new IllegalStateException("No usable celestial optical pipeline");
        }
        if(compiled!=null&&!compiled.isClosed())compiled.close();
        definition=candidate;compiled=replacement;format=targetFormat;return true;
    }
    private void resize(int w,int h,GpuFormat cf,GpuFormat df){
        var device=RenderSystem.getDevice();
        if(colorCopy==null||colorCopy.isClosed()||colorCopy.getWidth(0)!=w||colorCopy.getHeight(0)!=h||colorCopy.getFormat()!=cf){
            if(colorView!=null)colorView.close();
            if(colorCopy!=null)colorCopy.close();
            colorCopy=device.createTexture(()->"Celestial scene color",GpuTexture.USAGE_COPY_DST|GpuTexture.USAGE_TEXTURE_BINDING,cf,w,h,1,1);
            colorView=device.createTextureView(colorCopy);
        }
        if(depthCopy==null||depthCopy.isClosed()||depthCopy.getWidth(0)!=w||depthCopy.getHeight(0)!=h||depthCopy.getFormat()!=df){
            if(depthView!=null)depthView.close();
            if(depthCopy!=null)depthCopy.close();
            depthCopy=device.createTexture(()->"Celestial world depth",GpuTexture.USAGE_COPY_DST|GpuTexture.USAGE_TEXTURE_BINDING,df,w,h,1,1);
            depthView=device.createTextureView(depthCopy);
        }
    }
    void render(GameRenderer renderer,Matrix4f view,GpuBufferSlice projection,List<CelestialOptics.Lens> lenses){
        if(failed||lenses.isEmpty()||projection.buffer().isClosed())return;
        boolean used=false;
        try{
            var device=RenderSystem.tryGetDevice();
            if(device==null||!(device.createCommandEncoder() instanceof FrontendCommandEncoder encoder)||encoder.isInRenderPass())return;
            var target=renderer.mainRenderTarget();
            var color=target.getColorTextureView();var depth=target.getDepthTextureView();
            int w=target.width,h=target.height;
            if(w<=0||h<=0||color==null||depth==null||color.isClosed()||depth.isClosed()
                    ||color.baseMipLevel()!=0||depth.baseMipLevel()!=0||color.getWidth(0)!=w||color.getHeight(0)!=h
                    ||depth.getWidth(0)!=w||depth.getHeight(0)!=h
                    ||(color.texture().usage()&GpuTexture.USAGE_COPY_SRC)==0||(depth.texture().usage()&GpuTexture.USAGE_COPY_SRC)==0){
                if(!warned){warned=true;LOG.warn("World attachments unavailable; particle-free celestial meshes retained");}return;
            }
            if(!compile(color.texture().getFormat()))return;
            resize(w,h,color.texture().getFormat(),depth.texture().getFormat());
            encoder.copyTextureToTexture(color.texture(),colorCopy,0,0,0,0,0,w,h);
            encoder.copyTextureToTexture(depth.texture(),depthCopy,0,0,0,0,0,w,h);
            if(nearest==null||nearest.isClosed())nearest=device.createSampler(AddressMode.CLAMP_TO_EDGE,AddressMode.CLAMP_TO_EDGE,FilterMode.NEAREST,FilterMode.NEAREST,1,OptionalDouble.empty());
            if(buffer==null)buffer=new StagedVertexBuffer(()->"Celestial refraction proxies",RenderType.SMALL_BUFFER_SIZE);
            used=true;
            // All four positions carry the same camera-relative lens center.
            // RG encodes a corner, B encodes sqrt(radius/8), A is lens strength.
            // No custom vertex format or new uniforms; vertex shader expands the proxy.
            var draw=buffer.appendDraw(definition.getVertexFormatBinding(0),PrimitiveTopology.QUADS,RenderSystem.getProjectionType().vertexSorting());
            var v=buffer.getVertexBuilder(draw);
            for(var l:lenses){
                float radius=(float)Math.sqrt(Math.min(8.,l.radius())/8.);
                float power=(float)l.strength();
                for(int i=0;i<4;i++){
                    float u=(i==1||i==2)?1f:0f,t=(i>=2)?1f:0f;
                    v.addVertex((float)l.x(),(float)l.y(),(float)l.z()).setColor(u,t,radius,power);
                }
            }
            buffer.upload();RenderSystem.resizeAllAutoStorageIndexBuffers();
            var info=buffer.getExecuteInfo(draw);if(info==null||info.indexCount()==0)return;
            var indices=info.indexBuffer();if(indices==null)return;
            var transforms=RenderSystem.getDynamicUniforms().writeTransform(view,WHITE,ZERO,IDENTITY);
            var descriptor=RenderPassDescriptor.builder(()->"Celestial world refraction").withColorAttachment(color).build();
            try(RenderPass pass=encoder.createRenderPass(descriptor)){
                pass.setPipeline(compiled);RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("Projection",projection);pass.setUniform("DynamicTransforms",transforms);
                pass.setUniform("SceneColor",colorView,nearest);pass.setUniform("SceneDepth",depthView,nearest);
                pass.setVertexBuffer(0,info.vertexBuffer().slice());
                pass.setIndexBuffer(indices,info.indexType());
                pass.drawIndexed(info.indexCount(),1,info.firstIndex(),info.baseVertex(),0);
            }
            if(!reported){reported=true;LOG.info("Celestial depth-aware world refraction submitted; {} optical fields",lenses.size());}
        }catch(RuntimeException|IOException e){failed=true;LOG.error("Celestial optical pass unavailable; GPU meshes retained",e);}
        finally{if(used&&buffer!=null)try{buffer.endFrame();}catch(RuntimeException e){failed=true;LOG.error("Celestial optical buffer cleanup failed",e);}}
    }
    @Override public void close(){
        if(buffer!=null){buffer.close();buffer=null;}
        if(colorView!=null){colorView.close();colorView=null;}
        if(depthView!=null){depthView.close();depthView=null;}
        if(colorCopy!=null){colorCopy.close();colorCopy=null;}
        if(depthCopy!=null){depthCopy.close();depthCopy=null;}
        if(nearest!=null){nearest.close();nearest=null;}
        if(compiled!=null){if(!compiled.isClosed())compiled.close();compiled=null;}
        failed=false;reported=false;warned=false;
    }
    private static final class Source implements ShaderSource{
        private final String vertex=read("celestial_refraction.vsh"),fragment=read("celestial_refraction.fsh");
        Source()throws IOException{}
        private static String read(String name)throws IOException{
            try(var in=CelestialRefraction.class.getResourceAsStream("/assets/orbitalcannon/shaders/core/"+name)){
                if(in==null)throw new IOException("Missing "+name);
                return new String(in.readAllBytes(),StandardCharsets.UTF_8);
            }
        }
        @Override public String getShader(Identifier id,ShaderType type){
            if(!SHADER.equals(id))throw new IllegalArgumentException("Unexpected shader "+id);
            return switch(type){case VERTEX->vertex;case FRAGMENT->fragment;};
        }
        @Override public CachedIncludeSource getInclude(Identifier id){return CachedIncludeSource.createError("Self-contained celestial refraction: "+id);}
        @Override public void close(){}
    }
}
