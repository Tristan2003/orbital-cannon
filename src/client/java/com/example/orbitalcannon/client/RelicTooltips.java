package com.example.orbitalcannon.client;
import com.example.orbitalcannon.CelestialBalance;
import com.example.orbitalcannon.OrbitalCannonMod;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
/** Ability information in nominal health points, not hearts. */
final class RelicTooltips {
    private RelicTooltips(){}
    static void register(){
        ItemTooltipCallback.EVENT.register((stack,context,type,lines)->{
            if(com.example.orbitalcannon.EdenAppleItem.isApple(stack)){
                var mode=com.example.orbitalcannon.EdenAppleItem.mode(stack);
                lines.add(Component.literal(mode.label+" — "+mode.description).withStyle(ChatFormatting.AQUA));
                lines.add(Component.literal(mode.control+" | R: ability wheel").withStyle(ChatFormatting.GRAY));
                lines.add(Component.literal("Reusable • no item cooldown").withStyle(ChatFormatting.DARK_GRAY));
                return;
            }
            int kind=OrbitalCannonMod.livingRelicKind(stack.getItem());
            if(kind<0){
                int divine=OrbitalCannonMod.divineRelicKind(stack.getItem());
                if(divine<0)return;
                String key="tooltip.orbitalcannon.divine."+divine+".";
                lines.add(Component.translatable(key+"ability").withStyle(ChatFormatting.AQUA));
                lines.add(Component.translatable(key+"stats").withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable("tooltip.orbitalcannon.divine."+(divine==3?"defense":"offense")).withStyle(ChatFormatting.DARK_GRAY));
                return;
            }
            String key="tooltip.orbitalcannon.relic."+kind+".";
            lines.add(Component.translatable(key+"ability").withStyle(ChatFormatting.AQUA));
            var damage=switch(kind){
                case 0->Component.translatable(key+"damage",CelestialBalance.JUDGEMENT_EDGE_DAMAGE,CelestialBalance.JUDGEMENT_MAX_DAMAGE);
                case 1->Component.translatable(key+"damage",CelestialBalance.HALO_DAMAGE);
                case 2->Component.translatable(key+"damage",CelestialBalance.CHOIR_DAMAGE);
                default->Component.translatable(key+"damage",CelestialBalance.CHERUB_BOLT_DAMAGE,CelestialBalance.CHERUB_FINAL_DAMAGE);
            };
            lines.add(damage.withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable(key+"range").withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("tooltip.orbitalcannon.relic.reusable").withStyle(ChatFormatting.DARK_GRAY));
        });
    }
}
