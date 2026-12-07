package com.example.orbitalcannon.mixin;

import com.example.orbitalcannon.OrbitalCannonMod;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.CustomModelDataProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Render-only animation clock. Never changes an ItemStack or sends packets. */
@Mixin(CustomModelDataProperty.class)
public abstract class RiftKeyModelMixin {
    @Inject(method="get(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/entity/ItemOwner;I)F",
            at=@At("HEAD"),cancellable=true,require=0)
    private void orbitalcannon$frame(ItemStack stack,ClientLevel level,ItemOwner owner,int seed,CallbackInfoReturnable<Float> cir){
        if(OrbitalCannonMod.ORBITAL_REMOTE==null||!stack.is(OrbitalCannonMod.ORBITAL_REMOTE))return;
        if(((CustomModelDataProperty)(Object)this).index()!=127)return;
        // 24 poses over a 1.6-second rotation, including inventory and item frames.
        long time=Math.floorMod(System.nanoTime(),1_600_000_000L);
        cir.setReturnValue((float)(time*24L/1_600_000_000L));
    }
}
