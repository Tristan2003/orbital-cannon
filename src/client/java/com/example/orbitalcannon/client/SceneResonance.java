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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.OptionalDouble;

/** Optional, independently authored scene-space eclipse. All copies, uploads and compilation
 * occur outside the pass. Never sample a texture while it is attached for writing. */
final class SceneResonance implements AutoCloseable {
    private static final Logger LOG=LoggerFactory.getLogger("OrbitalCannon/SceneResonance");
    private static final Identifier SHADER=Identifier.fromNamespaceAndPath("orbitalcannon","core/scene_resonance");
    private final Vector4f opticalColor=new Vector4f(1,1,1,1);
    // ModelOffset is unused by the fullscreen quad; ABI 8 carries optical settings here.
    private final Vector3f opticalSettings=new Vector3f();
    private RenderPipeline definition;
    private CompiledRenderPipeline compiled;
    private GpuFormat format;
    private GpuTexture sceneCopy;
    private GpuTextureView sceneView;
    private GpuTexture depthCopy;
    private GpuTextureView depthView;
    private boolean depthReady, depthWarning, depthLogged, earlyColorReady, colorWarning;
    private GpuSampler nearest;
    private StagedVertexBuffer buffer;
    private boolean failed, reported;
    private long nextShaderPoll, revision;
    private String attemptedVertex, attemptedFragment;
    private GpuFormat attemptedFormat;
    private StudioPreset lastDrawPreset;
    private static final String STUDIO_ABI="// EVENT_HORIZON_STUDIO_ABI=21";
    private static final java.util.Set<String> warnedOverrides=new java.util.HashSet<>();
    private static final java.nio.file.Path OVERRIDES=net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("event-horizon-studio");


    /** Called only outside a render pass. Compile a replacement before retiring the old pipeline. */
    private boolean compile(GpuFormat targetFormat) throws IOException {
        long now=System.nanoTime();
        boolean usable=compiled!=null&&!compiled.isClosed()&&format==targetFormat;
        if(usable&&now<nextShaderPoll)return true;
        nextShaderPoll=now+1_000_000_000L;
        String vertex,fragment;
        try {
            vertex=Source.read("scene_resonance.vsh",true);
            fragment=Source.read("scene_resonance.fsh",true);
        } catch(IOException e){
            if(usable){LOG.warn("Studio shader read failed; keeping previous pipeline: {}",e.getMessage());return true;}
            vertex=Source.read("scene_resonance.vsh",false);
            fragment=Source.read("scene_resonance.fsh",false);
        }
        if(usable&&attemptedFormat==targetFormat&&vertex.equals(attemptedVertex)&&fragment.equals(attemptedFragment))return true;
        attemptedVertex=vertex;attemptedFragment=fragment;attemptedFormat=targetFormat;
        try {
            replacePipeline(targetFormat,vertex,fragment);
            LOG.info("Studio scene shader compiled (revision {})",revision);
        } catch(RuntimeException error){
            LOG.warn("Studio shader rejected; retaining last working shader",error);
            if(!usable){
                // A broken override on first launch must not disable the built-in effect.
                replacePipeline(targetFormat,Source.read("scene_resonance.vsh",false),Source.read("scene_resonance.fsh",false));
                LOG.info("Studio loaded bundled shader as fallback");
            }
        }
        return compiled!=null&&!compiled.isClosed()&&format==targetFormat;
    }
    private void replacePipeline(GpuFormat targetFormat,String vertex,String fragment){
        long id=++revision;
        Identifier shader=Identifier.fromNamespaceAndPath("orbitalcannon","core/scene_resonance_studio_"+id);
        var bindings=BindGroupLayout.builder()
                .withUniform("SceneColor",UniformType.COMBINED_IMAGE_SAMPLER)
                .withUniform("SceneDepth",UniformType.COMBINED_IMAGE_SAMPLER).build();
        var candidate=RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath("orbitalcannon","pipeline/scene_resonance_studio_"+id))
                .withVertexShader(shader).withFragmentShader(shader)
                .withBindGroupLayout(bindings)
                .withPrimitiveTopology(PrimitiveTopology.QUADS).withCull(false)
                .withColorTargetState(new ColorTargetState(Optional.of(new BlendFunction(BlendFactor.SRC_ALPHA,BlendFactor.ONE_MINUS_SRC_ALPHA,BlendFactor.ZERO,BlendFactor.ONE)),targetFormat,ColorTargetState.WRITE_ALL))
                .withDepthStencilState(Optional.empty()).build();
        CompiledRenderPipeline replacement;
        try(ShaderSource source=new Source(shader,vertex,fragment)){
            var pending=RenderSystem.getDevice().compilePipeline(candidate,source,Runnable::run).join();
            if(pending==null||pending==CompiledRenderPipeline.Pending.NULL)throw new IllegalStateException("No pending scene pipeline");
            replacement=pending.finishCompile();
            if(replacement==null||replacement.isClosed())throw new IllegalStateException("No usable scene pipeline");
        }
        var old=compiled;
        definition=candidate;compiled=replacement;format=targetFormat;
        if(old!=null&&!old.isClosed())old.close();
    }
    private void resize(int w,int h,GpuFormat f){
        if(sceneCopy!=null&&!sceneCopy.isClosed()&&sceneCopy.getWidth(0)==w&&sceneCopy.getHeight(0)==h&&sceneCopy.getFormat()==f)return;
        // Resize only between passes; the backend manages resource retirement.
        if(sceneView!=null){sceneView.close();sceneView=null;}
        if(sceneCopy!=null){sceneCopy.close();sceneCopy=null;}
        var device=RenderSystem.getDevice();
        sceneCopy=device.createTexture(()->"Event Horizon scene snapshot",GpuTexture.USAGE_COPY_DST|GpuTexture.USAGE_TEXTURE_BINDING,f,w,h,1,1);
        sceneView=device.createTextureView(sceneCopy);
    }
    /** Capture world depth at END_MAIN, before later GUI/hand passes can clear it.
     * No copy is attempted inside a live pass. Never reuse a previous frame's depth. */
    void captureWorldDepth(GameRenderer renderer,boolean requested){
        depthReady=false;earlyColorReady=false;
        if(!requested || failed)return;
        try {
            var device=RenderSystem.tryGetDevice();
            if(device==null || !(device.createCommandEncoder() instanceof FrontendCommandEncoder encoder) || encoder.isInRenderPass()){
                warnDepth("END_MAIN encoder not outside render pass");return;
            }
            var target=renderer.mainRenderTarget();var source=target.getDepthTextureView();
            var color=target.getColorTextureView();
            if(source==null||source.isClosed()||source.baseMipLevel()!=0){warnDepth("world depth attachment unavailable");return;}
            var texture=source.texture();int w=target.width,h=target.height;
            if(w<=0||h<=0||source.getWidth(0)!=w||source.getHeight(0)!=h||(texture.usage()&GpuTexture.USAGE_COPY_SRC)==0){
                warnDepth("world depth attachment does not support matching-size copy");return;
            }
            if(depthCopy==null||depthCopy.isClosed()||depthCopy.getWidth(0)!=w||depthCopy.getHeight(0)!=h||depthCopy.getFormat()!=texture.getFormat()){
                if(depthView!=null){depthView.close();depthView=null;}
                if(depthCopy!=null){depthCopy.close();depthCopy=null;}
                depthCopy=device.createTexture(()->"Event Horizon world depth snapshot",GpuTexture.USAGE_COPY_DST|GpuTexture.USAGE_TEXTURE_BINDING,texture.getFormat(),w,h,1,1);
                depthView=device.createTextureView(depthCopy);
            }
            encoder.copyTextureToTexture(texture,depthCopy,0,0,0,0,0,w,h);
            depthReady=true;
            if(!depthLogged){depthLogged=true;LOG.info("World depth snapshot captured before GUI: {}x{} {}",w,h,texture.getFormat());}
            // Preserve the proven depth snapshot even if an alternative renderer does not
            // expose a compatible early colour attachment.
            try {
                if(color==null||color.isClosed()||color.baseMipLevel()!=0||color.getWidth(0)!=w||color.getHeight(0)!=h
                        ||(color.texture().usage()&GpuTexture.USAGE_COPY_SRC)==0)throw new IllegalStateException("early colour attachment unavailable");
                resize(w,h,color.texture().getFormat());
                encoder.copyTextureToTexture(color.texture(),sceneCopy,0,0,0,0,0,w,h);
                earlyColorReady=true;
            }catch(RuntimeException error){warnColor(error);}

        }catch(RuntimeException error){
            if(!depthWarning){depthWarning=true;LOG.warn("Early world depth capture failed; retaining visible-world mesh fallback",error);}
        }
    }
    private void warnDepth(String reason){if(!depthWarning){depthWarning=true;LOG.warn("World depth snapshot unavailable: {}; retaining visible-world mesh fallback",reason);}}
    private void warnColor(RuntimeException error){if(!colorWarning){colorWarning=true;LOG.warn("Early world colour unavailable; retaining late colour/depth-aware rendering (HUD may remain)",error);}}
    boolean render(GameRenderer renderer,RiftVisuals.Frame f,double x,double y,double z,
                   Matrix4f view,GpuBufferSlice projection,double opacity,double excavationDepth){
        boolean ready=depthReady, early=earlyColorReady;depthReady=false;earlyColorReady=false;
        if(!ready||failed||opacity<=0||view==null||projection==null||projection.buffer().isClosed())return false;
        boolean used=false;
        try{
            var device=RenderSystem.tryGetDevice();
            if(device==null||!(device.createCommandEncoder() instanceof FrontendCommandEncoder encoder)||encoder.isInRenderPass())return false;
            var target=renderer.mainRenderTarget();
            var color=target.getColorTextureView();var depth=depthView;
            if(color==null||depth==null||color.isClosed()||depth.isClosed())return false;
            int w=target.width,h=target.height;
            if(w<=0||h<=0||color.baseMipLevel()!=0||depth.baseMipLevel()!=0||color.getWidth(0)!=w||color.getHeight(0)!=h||depth.getWidth(0)!=w||depth.getHeight(0)!=h)return false;
            var colorTexture=color.texture();var depthTexture=depth.texture();
            if((depthTexture.usage()&GpuTexture.USAGE_TEXTURE_BINDING)==0)return false;
            if(early && (sceneCopy==null||sceneCopy.isClosed()||sceneView==null||sceneView.isClosed()||sceneCopy.getWidth(0)!=w||sceneCopy.getHeight(0)!=h||sceneCopy.getFormat()!=colorTexture.getFormat())){
                early=false;warnColor(new IllegalStateException("early colour format or size changed"));
            }
            if(!compile(colorTexture.getFormat()))return false;
            if(!early){
                if((colorTexture.usage()&GpuTexture.USAGE_COPY_SRC)==0)return false;
                resize(w,h,colorTexture.getFormat());
                encoder.copyTextureToTexture(colorTexture,sceneCopy,0,0,0,0,0,w,h);
            }
            if(nearest==null||nearest.isClosed())nearest=device.createSampler(AddressMode.CLAMP_TO_EDGE,AddressMode.CLAMP_TO_EDGE,FilterMode.NEAREST,FilterMode.NEAREST,1,OptionalDouble.empty());
            if(buffer==null)buffer=new StagedVertexBuffer(()->"Event Horizon fullscreen resonance",RenderType.SMALL_BUFFER_SIZE);
            // Prefer the early world-only colour. Late colour is retained as a compatibility fallback.
            used=true;
            var draw=buffer.appendDraw(definition.getVertexFormatBinding(0),PrimitiveTopology.QUADS,RenderSystem.getProjectionType().vertexSorting());
            var v=buffer.getVertexBuilder(draw);
            CinematicBlackout.mesh((px,py,pz,a)->v.addVertex(px,py,pz).setColor(255,255,255,255),1);
            buffer.upload();
            RenderSystem.resizeAllAutoStorageIndexBuffers();
            var info=buffer.getExecuteInfo(draw);
            if(info==null||info.indexCount()==0)return false;
            var indices=info.indexBuffer();if(indices==null)return false;
            // Same std140 transform layout as vanilla. Metadata is packed in the otherwise unused TextureMat.
            StudioPreset preset=StudioPreset.current();
            if(!preset.equals(lastDrawPreset)){
                LOG.info("Studio GPU parameters: mainRadius={} secondaryRadius={} mainBurial={} secondaryBurial={} secondaryDistance={} speed={} rim={} lensStrength={} lensRadius={} secondaryLensStrength={} collapseRefraction={}",f.mainRadius(),preset.secondaryOrbRadius(),preset.burialPercent(),preset.secondaryBurialPercent(),preset.secondaryOrbDistance(),preset.maximumOrbitalSpeed(),preset.rimBrightness(),preset.lensingStrength(),preset.lensingRadiusMultiplier(),preset.secondaryLensingStrength(),preset.collapseRefractionStrength());
                lastDrawPreset=preset;
            }
            Matrix4f data=new Matrix4f().zero()
                    .m00((float)f.age()).m01((float)f.charge()).m02((float)f.mainRadius()).m03((float)opacity)
                    .m10((float)RealisticRift.opening(RiftVisuals.visualFrame(f))).m11((float)RealisticRift.radius(RiftVisuals.visualFrame(f))).m12((float)preset.secondaryOrbDistance()).m13(1f)
                    .m20((float)(preset.burialPercent()/100)).m21((float)preset.secondaryOrbRadius())
                    .m22((float)preset.maximumOrbitalSpeed()).m23((float)(preset.rimBrightness()/100))
                    .m30((float)x).m31((float)y).m32((float)z).m33(1f+(float)(preset.secondaryBurialPercent()/100));
            opticalSettings.set((float)(preset.lensingStrength()/100),(float)preset.lensingRadiusMultiplier(),(float)(preset.secondaryLensingStrength()/100));
            // RGB modulation is otherwise unused by this fullscreen pass; alpha remains opacity.
            // G packs jets (.03125), disk (.0625), arcs (.125), debris (.25), pressure dome (.5).
            opticalColor.set((float)(preset.collapseRefractionStrength()/100),.96875f,GpuProbe.cameraShakeEnabled()?1f:0f,1f);
            var transforms=RenderSystem.getDynamicUniforms().writeTransform(view,opticalColor,opticalSettings,data);
            var descriptor=RenderPassDescriptor.builder(()->"Event Horizon depth-aware scene resonance").withColorAttachment(color).build();
            try(RenderPass pass=encoder.createRenderPass(descriptor)){
                pass.setPipeline(compiled);
                RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("Projection",projection);
                pass.setUniform("DynamicTransforms",transforms);
                pass.setUniform("SceneColor",sceneView,nearest);
                pass.setUniform("SceneDepth",depth,nearest);
                pass.setVertexBuffer(0,info.vertexBuffer().slice());
                pass.setIndexBuffer(indices,info.indexType());
                pass.drawIndexed(info.indexCount(),1,info.firstIndex(),info.baseVertex(),0);
            }
            if(!reported){reported=true;LOG.info("Depth-aware scene resonance draw submitted ({})",early?"early world color + depth, late immersive composite":"late color compatibility fallback + early depth");}
            return true;
        }catch(RuntimeException|IOException error){
            failed=true;LOG.error("Depth-aware scene resonance unavailable; reverting to Stage 3 mesh eclipse",error);return false;
        }finally{
            if(used&&buffer!=null)try{buffer.endFrame();}catch(RuntimeException error){failed=true;LOG.error("Scene buffer cleanup failed; disabling post-process",error);}
        }
    }
    @Override public void close(){
        if(buffer!=null){buffer.close();buffer=null;}
        if(sceneView!=null){sceneView.close();sceneView=null;}
        if(sceneCopy!=null){sceneCopy.close();sceneCopy=null;}
        if(depthView!=null){depthView.close();depthView=null;}
        if(depthCopy!=null){depthCopy.close();depthCopy=null;}
        depthReady=false;earlyColorReady=false;depthLogged=false;depthWarning=false;colorWarning=false;
        if(nearest!=null){nearest.close();nearest=null;}
        if(compiled!=null){if(!compiled.isClosed())compiled.close();compiled=null;}
        failed=false;reported=false;lastDrawPreset=null;nextShaderPoll=0;attemptedVertex=null;attemptedFragment=null;attemptedFormat=null;
    }
    private static final class Source implements ShaderSource {
        private final Identifier shader;
        private final String vertex,fragment;
        Source(Identifier shader,String vertex,String fragment){this.shader=shader;this.vertex=vertex;this.fragment=fragment;}
        private static String read(String name,boolean override)throws IOException{
            var path=OVERRIDES.resolve(name);
            if(override&&java.nio.file.Files.exists(path)){
                if(java.nio.file.Files.size(path)>262144)throw new IOException("Shader override too large: "+name);
                String custom=java.nio.file.Files.readString(path,StandardCharsets.UTF_8);
                // Older overrides silently ignore Studio metadata or use incompatible interfaces.
                // Preserve user files, but never select an outdated contract over the bundled shader.
                if(custom.contains(STUDIO_ABI))return custom;
                if(warnedOverrides.add(name))LOG.warn("Ignoring outdated Studio shader override {}; using bundled ABI 21. Your file is unchanged.",path.toAbsolutePath());
            }
            try(InputStream in=SceneResonance.class.getResourceAsStream("/assets/orbitalcannon/shaders/core/"+name)){
                if(in==null)throw new IOException("Missing shader "+name);
                return new String(in.readAllBytes(),StandardCharsets.UTF_8);
            }
        }
        @Override public String getShader(Identifier id,ShaderType type){
            if(!shader.equals(id))throw new IllegalArgumentException("Unexpected shader "+id);
            return switch(type){case VERTEX -> vertex;case FRAGMENT -> fragment;};
        }
        @Override public CachedIncludeSource getInclude(Identifier id){return CachedIncludeSource.createError("Self-contained shader: "+id);}
        @Override public void close(){}
    }
}
