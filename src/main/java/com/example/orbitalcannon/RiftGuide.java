package com.example.orbitalcannon;

import java.util.Arrays;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

/** Vanilla written book, awarded once per player per save. No registry additions. */
final class RiftGuide {
    private static final String RECEIVED="event_horizon_guide_received_v1";
    private static final String[] PAGES={
        "EVENT HORIZON\n\nFIELD MANUAL\n\nThe Rift Key\n\nA singularity weapon of immense power. Read this manual before your first strike.\n\nDo not test near your base.",
        "01 / CRAFTING\n\nCrafting table:\n. E .\nN S N\nO A O\n\nE: Eye of Ender\nN: Netherite ingot\nS: Nether Star\nO: Crying obsidian\nA: Amethyst shard",
        "02 / TARGETING\n\nHold the Rift Key. Aim at a block up to 512 blocks away. Right-click to lock. Right-click again within 20 seconds to fire. Sneak + right-click cancels.\n\nEvery shot is destructive.",
        "03 / SAFETY\n\nThe cut radius is 20 blocks. Bedrock is removed. Entities within 30 blocks horizontally may be killed at any height. Gravity reaches 500 blocks; impact status effects reach 200.\n\nStay well clear.",
        "04 / TIMELINE\n\n0-12s: Formation\n4-9s: Six fragments\n7s: Motion slows\n12-16s: Silent horizon\n16s: Impact\n\nThe impact releases a pressure dome and a vertical discharge.",
        "05 / THE RIFT\n\nOrbiting debris, energy arcs, an accretion disk and plasma jets build around the singularity. Gravity lifts entities into orbital paths.\n\nVisual effects require the depth-aware renderer.",
        "06 / STUDIO\n\nF8 opens the locked preset. No cooldown, but only one strike can run at a time. The aiming preview cannot fire.\n\nCamera shake can be disabled in the render configuration.",
        "07 / SURVIVAL\n\nThe key is reusable. Back up important worlds before firing. Do not aim at your home or other players unless you intend to destroy the area.\n\nThe world does not recover automatically.",
        "08 / RIFT ARMOUR\n\nCraft each piece from matching netherite armour, a Nether Star and crying obsidian in one row. Wear all four to resist the Rift. The suit extracts you from the cut if safe ground is available.",
        "09 / EDEN APPLE: JUDGEMENT\n\nHold Eden Apple, press R and choose Judgement. Aim at a mob or block within 64 blocks. Left-click to call a light spear after a brief charge. A 6-block blast damages and throws mobs of any disposition. Terrain stays intact. Players are excluded; pets and villagers are not protected unless wearing full Rift armour. No cooldown.",
        "10 / SERAPH HALO\n\nSelect Halo in the Eden Apple wheel. Aim at a block within 48 blocks. Right-click to create a 6s prison. It lifts and damages mobs of any disposition and strongly redirects mob-fired projectiles. No cooldown or terrain damage.",
        "11 / CHOIR CANNON\n\nSelect Choir in the Eden Apple wheel. Aim at terrain up to 72 blocks away. Six nodes converge in 1.8s, then a wave expands to 18 blocks. Hostile mobs take 36 damage and powerful knockback. No cooldown.",
        "12 / CHERUB ARRAY\n\nSelect Cherub in the Eden Apple wheel. Right-click to summon six orbiting light sentinels for 12s. They fire in turn at visible mobs of any disposition within 24 blocks, then combine for a 36-damage final burst. No cooldown."
    };
    static void grant(ServerPlayer player){
        // addTag returns false when this persistent marker already exists.
        if(!player.addTag(RECEIVED))return;
        var pages=Arrays.stream(PAGES).map(s->Filterable.<Component>passThrough(Component.literal(s))).toList();
        var book=new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT,new WrittenBookContent(
                Filterable.passThrough("Event Horizon: Field Manual"),"Event Horizon",0,pages,true));
        // Inventory add may consume some or all of the stack. Drop any
        // remainder if the inventory is full, rather than losing the manual.
        player.getInventory().add(book);
        if(!book.isEmpty()){
            var dropped=new ItemEntity(player.level(),player.getX(),player.getY()+.5,player.getZ(),book);
            if(!player.level().addFreshEntity(dropped))player.removeTag(RECEIVED);
        }
    }
    private RiftGuide(){}
}
