package com.example.orbitalcannon.mixin;

import com.example.orbitalcannon.client.GpuProbe;
import com.example.orbitalcannon.client.CelestialGpu;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    // Optional classic transparency hook. If bypassed by an alternative renderer,
    // diagnostics report the missing submissions instead of hiding the original effect.
    @Inject(method="executeClassicTransparency", at=@At("TAIL"), require=0)
    private void orbitalcannon$draw(ChunkSectionsToRender sections, FeatureRenderDispatcher.PreparedFrame features,
                                    RenderPass pass, CallbackInfo ci) {
        GpuProbe.draw(pass);
        CelestialGpu.draw(pass);
    }
}
