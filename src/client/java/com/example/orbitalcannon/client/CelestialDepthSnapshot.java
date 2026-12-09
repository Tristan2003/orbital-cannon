package com.example.orbitalcannon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.frontend.FrontendCommandEncoder;
import net.minecraft.client.renderer.GameRenderer;
import org.slf4j.LoggerFactory;

/** Single immutable world depth snapshot, shared by the two sequential post passes.
 * No snapshot is reused across frames, and ownership stays here. */
final class CelestialDepthSnapshot implements AutoCloseable{
    private static final org.slf4j.Logger LOG=LoggerFactory.getLogger("OrbitalCannon/CelestialDepth");
    private GpuTexture copy;
    private GpuTextureView view;
    private boolean warned;
    GpuTextureView capture(GameRenderer renderer){
        try{
            var device=RenderSystem.tryGetDevice();
            if(device==null||!(device.createCommandEncoder() instanceof FrontendCommandEncoder encoder)||encoder.isInRenderPass())return null;
            var target=renderer.mainRenderTarget();
            var source=target.getDepthTextureView();
            int w=target.width,h=target.height;
            if(w<=0||h<=0||source==null||source.isClosed()||source.baseMipLevel()!=0||source.getWidth(0)!=w||source.getHeight(0)!=h
                    ||(source.texture().usage()&GpuTexture.USAGE_COPY_SRC)==0)return null;
            var format=source.texture().getFormat();
            if(copy==null||copy.isClosed()||view==null||view.isClosed()||copy.getWidth(0)!=w||copy.getHeight(0)!=h||copy.getFormat()!=format){
                close();
                copy=device.createTexture(()->"Celestial shared world depth",GpuTexture.USAGE_COPY_DST|GpuTexture.USAGE_TEXTURE_BINDING,format,w,h,1,1);
                view=device.createTextureView(copy);
            }
            encoder.copyTextureToTexture(source.texture(),copy,0,0,0,0,0,w,h);
            return view;
        }catch(RuntimeException e){
            if(!warned){warned=true;LOG.warn("Celestial depth snapshot unavailable; GPU meshes retained",e);}
            return null;
        }
    }
    @Override public void close(){
        if(view!=null){view.close();view=null;}
        if(copy!=null){copy.close();copy=null;}
    }
}
