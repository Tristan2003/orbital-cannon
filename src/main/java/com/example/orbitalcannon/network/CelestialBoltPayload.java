package com.example.orbitalcannon.network;

import com.example.orbitalcannon.OrbitalCannonMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server-authoritative presentation only; coordinates are fixed-point 1/32 block. */
public record CelestialBoltPayload(int ax, int ay, int az, int bx, int by, int bz) implements CustomPacketPayload {
    public static final Type<CelestialBoltPayload> TYPE=new Type<>(Identifier.fromNamespaceAndPath(OrbitalCannonMod.MOD_ID,"celestial_bolt_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf,CelestialBoltPayload> CODEC=StreamCodec.composite(
            ByteBufCodecs.INT, CelestialBoltPayload::ax,
            ByteBufCodecs.INT, CelestialBoltPayload::ay,
            ByteBufCodecs.INT, CelestialBoltPayload::az,
            ByteBufCodecs.INT, CelestialBoltPayload::bx,
            ByteBufCodecs.INT, CelestialBoltPayload::by,
            ByteBufCodecs.INT, CelestialBoltPayload::bz,
            CelestialBoltPayload::new);
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
