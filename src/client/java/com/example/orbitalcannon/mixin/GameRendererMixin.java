package com.example.orbitalcannon.mixin;
import com.example.orbitalcannon.client.GpuProbe;
import com.example.orbitalcannon.client.CelestialGpu;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method="render()V", at=@At("TAIL"), require=0)
    private void orbitalcannon$cinematic(CallbackInfo ci) { GpuProbe.renderCinematic((GameRenderer)(Object)this); }
    @Inject(method="close", at=@At("RETURN"), require=0)
    private void orbitalcannon$close(CallbackInfo ci) { GpuProbe.close(); CelestialGpu.close(); }
}
