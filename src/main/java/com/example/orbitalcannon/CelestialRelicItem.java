package com.example.orbitalcannon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Relics are reusable without item cooldowns and never routed to OrbitalStrike. */
final class CelestialRelicItem extends Item {
    private final CelestialArsenal.Kind kind;
    CelestialRelicItem(Properties properties,CelestialArsenal.Kind kind){super(properties);this.kind=kind;}
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        if(kind==CelestialArsenal.Kind.JUDGEMENT)return InteractionResult.PASS;
        if(!(level instanceof ServerLevel server)||!(player instanceof ServerPlayer sp))return InteractionResult.SUCCESS;
        if(!CelestialArsenal.cast(server,sp,kind))return InteractionResult.FAIL;
        return InteractionResult.SUCCESS;
    }
}
