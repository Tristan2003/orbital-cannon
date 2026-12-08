package com.example.orbitalcannon.network;

import com.example.orbitalcannon.OrbitalCannonMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server-authoritative presentation only; coordinates are fixed-point 1/32 block. */
public record CelestialVisualPayload(int id, int kind, int age, int x, int y, int z) implements CustomPacketPayload {
    public static final Type<CelestialVisualPayload> TYPE=new Type<>(Identifier.fromNamespaceAndPath(OrbitalCannonMod.MOD_ID,"celestial_visual_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf,CelestialVisualPayload> CODEC=StreamCodec.composite(
            ByteBufCodecs.INT, CelestialVisualPayload::id,
            ByteBufCodecs.INT, CelestialVisualPayload::kind,
            ByteBufCodecs.INT, CelestialVisualPayload::age,
            ByteBufCodecs.INT, CelestialVisualPayload::x,
            ByteBufCodecs.INT, CelestialVisualPayload::y,
            ByteBufCodecs.INT, CelestialVisualPayload::z,
            CelestialVisualPayload::new);
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
