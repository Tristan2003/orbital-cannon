package com.example.orbitalcannon.mixin;
import com.example.orbitalcannon.OrbitalCannonMod;
import com.example.orbitalcannon.network.RelicAttackPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Hooks the actual attack binding, not raw mouse input. One click = one intent. */
@Mixin(Minecraft.class)
public abstract class RelicAttackMixin {
    private static boolean orbitalcannon$melee(Minecraft mc){
        return mc.player!=null&&mc.level!=null&&mc.gameMode!=null&&!mc.player.isSpectator()
            &&OrbitalCannonMod.isAttackRelic(mc.player.getMainHandItem().getItem())
            &&com.example.orbitalcannon.EdenAppleItem.mode(mc.player.getMainHandItem()).melee()
            &&ClientPlayNetworking.canSend(RelicAttackPayload.TYPE);
    }
    @Inject(method="startAttack()Z",at=@At("HEAD"),cancellable=true,require=1)
    private void orbitalcannon$attack(CallbackInfoReturnable<Boolean> cir){
        Minecraft mc=(Minecraft)(Object)this;
        if(!orbitalcannon$melee(mc))return;
        if(!mc.player.isHandsBusy()&&!mc.player.isUsingItem()&&mc.player.isAlive()){
            ClientPlayNetworking.send(new RelicAttackPayload(1));
            mc.player.swing(InteractionHand.MAIN_HAND,mc.player.getMainHandItem().getAttackAnimation(),false);
        }
        cir.setReturnValue(true);
    }
    @Inject(method="continueAttack(Z)V",at=@At("HEAD"),cancellable=true,require=1)
    private void orbitalcannon$noMining(boolean down,CallbackInfo ci){
        Minecraft mc=(Minecraft)(Object)this;
        if(!orbitalcannon$melee(mc))return;
        if(mc.gameMode.isDestroying())mc.gameMode.stopDestroyBlock();
        ci.cancel();
    }
}
