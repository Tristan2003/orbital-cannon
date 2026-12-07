package com.example.orbitalcannon.network;

import com.example.orbitalcannon.OrbitalCannonMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server-authoritative strike coordinates sent to clients for presentation only. */
public record OrbitalBeamPayload(int x, int groundY, int z, int satelliteY, int chargeTicks, int radiusTenths)
        implements CustomPacketPayload {
    public static final Type<OrbitalBeamPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(OrbitalCannonMod.MOD_ID, "orbital_beam_suspense"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OrbitalBeamPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT, OrbitalBeamPayload::x,
                    ByteBufCodecs.INT, OrbitalBeamPayload::groundY,
                    ByteBufCodecs.INT, OrbitalBeamPayload::z,
                    ByteBufCodecs.INT, OrbitalBeamPayload::satelliteY,
                    ByteBufCodecs.INT, OrbitalBeamPayload::chargeTicks,
                    ByteBufCodecs.INT, OrbitalBeamPayload::radiusTenths,
                    OrbitalBeamPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
