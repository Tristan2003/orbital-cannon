package com.example.orbitalcannon;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import com.example.orbitalcannon.network.OrbitalBeamPayload;
import com.example.orbitalcannon.network.CelestialVisualPayload;
import com.example.orbitalcannon.network.CelestialBoltPayload;
import com.example.orbitalcannon.network.RiftTargetPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class OrbitalCannonMod implements ModInitializer {
    public static final String MOD_ID = "orbitalcannon";
    public static Item ORBITAL_REMOTE;

    /** Visual-only lookup for the baked item animation clock. */
    public static int livingRelicKind(Item item){
        if(item==CelestialArsenal.SPEAR)return 0;
        if(item==CelestialArsenal.HALO)return 1;
        if(item==CelestialArsenal.CHOIR)return 2;
        if(item==CelestialArsenal.CHERUB)return 3;
        return -1;
    }

    public static int divineRelicKind(Item item){
        if(item==DivineArsenal.BLADE)return 0;
        if(item==DivineArsenal.BOW)return 1;
        if(item==DivineArsenal.SCYTHE)return 2;
        if(item==DivineArsenal.SHIELD)return 3;
        return -1;
    }

    private static final java.util.Set<java.util.UUID> ATTACKS_THIS_TICK=new java.util.HashSet<>();
    public static boolean isAttackRelic(Item item){
        return item!=null&&(item==CelestialArsenal.SPEAR||item==DivineArsenal.BLADE||item==DivineArsenal.SCYTHE);
    }

    @Override
    public void onInitialize() {
        OrbitalSounds.init();
        RiftArmor.register();
        CelestialArsenal.register();
        DivineArsenal.register();
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.serverboundPlay().register(
                com.example.orbitalcannon.network.RelicAttackPayload.TYPE,com.example.orbitalcannon.network.RelicAttackPayload.CODEC);
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(
                com.example.orbitalcannon.network.RelicAttackPayload.TYPE,(payload,context)->{
            var p=context.player();
            if(payload.intent()!=1||!p.isAlive()||p.isSpectator()||p.isUsingItem())return;
            Item item=p.getMainHandItem().getItem();
            if(!isAttackRelic(item)||!ATTACKS_THIS_TICK.add(p.getUUID()))return;
            var level=p.level();
            if(item==CelestialArsenal.SPEAR)CelestialArsenal.cast(level,p,CelestialArsenal.Kind.JUDGEMENT);
            else DivineArsenal.attack(level,p,item);
        });
        PayloadTypeRegistry.clientboundPlay().register(OrbitalBeamPayload.TYPE, OrbitalBeamPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(CelestialVisualPayload.TYPE,CelestialVisualPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(CelestialBoltPayload.TYPE,CelestialBoltPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(com.example.orbitalcannon.network.DivineVisualPayload.TYPE,com.example.orbitalcannon.network.DivineVisualPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(com.example.orbitalcannon.network.AegisStatePayload.TYPE,com.example.orbitalcannon.network.AegisStatePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(RiftTargetPayload.TYPE,RiftTargetPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(com.example.orbitalcannon.network.RelicStatePayload.TYPE,com.example.orbitalcannon.network.RelicStatePayload.CODEC);
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->RiftGuide.grant(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->OrbitalRemoteItem.forget(handler.player.getUUID()));

        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, "orbital_remote");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);

        ORBITAL_REMOTE = Registry.register(
                BuiltInRegistries.ITEM, key,
                new OrbitalRemoteItem(new Item.Properties().setId(key).stacksTo(1).rarity(Rarity.EPIC)));

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(entries -> entries.accept(ORBITAL_REMOTE));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(entries -> {
            entries.accept(RiftArmor.HELMET);entries.accept(RiftArmor.CHESTPLATE);
            entries.accept(RiftArmor.LEGGINGS);entries.accept(RiftArmor.BOOTS);
            entries.accept(CelestialArsenal.SPEAR);entries.accept(CelestialArsenal.HALO);
            entries.accept(CelestialArsenal.CHOIR);entries.accept(CelestialArsenal.CHERUB);
            entries.accept(DivineArsenal.BLADE);entries.accept(DivineArsenal.BOW);entries.accept(DivineArsenal.SCYTHE);entries.accept(DivineArsenal.SHIELD);
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {OrbitalStrike.tickAll();CelestialArsenal.tick(server);DivineArsenal.tick(server);ATTACKS_THIS_TICK.clear();});
        // effect entities are saved with the world, so sweep them on start and stop
        ServerLifecycleEvents.SERVER_STARTED.register(Disp::killEverything);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            OrbitalStrike.clear();
            CelestialArsenal.clear();
            DivineArsenal.clear();
            ATTACKS_THIS_TICK.clear();
            Disp.killEverything(server);
        });
    }
}
