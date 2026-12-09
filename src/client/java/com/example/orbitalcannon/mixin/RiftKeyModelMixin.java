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
        int index=((CustomModelDataProperty)(Object)this).index();
        if(index==125){
            int kind=OrbitalCannonMod.livingRelicKind(stack.getItem());
            if(kind>=0||OrbitalCannonMod.ORBITAL_REMOTE!=null&&stack.is(OrbitalCannonMod.ORBITAL_REMOTE))
                cir.setReturnValue((float)com.example.orbitalcannon.client.RelicPresentation.handPose(stack,level,kind));
            return;
        }
        if(index==127&&OrbitalCannonMod.ORBITAL_REMOTE!=null&&stack.is(OrbitalCannonMod.ORBITAL_REMOTE)){
            long time=Math.floorMod(System.nanoTime(),1_600_000_000L);
            cir.setReturnValue((float)(time*24L/1_600_000_000L));
            return;
        }
        if(index!=126)return;
        int kind=OrbitalCannonMod.livingRelicKind(stack.getItem());
        if(kind<0)return;
        int active=com.example.orbitalcannon.client.RelicPresentation.frame(stack,level,kind);
        if(active>=0){cir.setReturnValue((float)active);return;}
        long period=switch(kind){case 0->2_400_000_000L;case 1->3_200_000_000L;case 2->1_600_000_000L;default->2_000_000_000L;};
        long time=Math.floorMod(System.nanoTime(),period);
        cir.setReturnValue((float)(time*16L/period));
    }
}
