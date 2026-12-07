package com.example.orbitalcannon.network;

import com.example.orbitalcannon.OrbitalCannonMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Authoritative lock state. A zero duration clears the client HUD. */
public record RiftTargetPayload(int x,int y,int z,int durationTicks) implements CustomPacketPayload {
    public static final Type<RiftTargetPayload> TYPE=new Type<>(Identifier.fromNamespaceAndPath(OrbitalCannonMod.MOD_ID,"rift_target"));
    public static final StreamCodec<RegistryFriendlyByteBuf,RiftTargetPayload> CODEC=StreamCodec.composite(
        ByteBufCodecs.INT,RiftTargetPayload::x,ByteBufCodecs.INT,RiftTargetPayload::y,
        ByteBufCodecs.INT,RiftTargetPayload::z,ByteBufCodecs.INT,RiftTargetPayload::durationTicks,RiftTargetPayload::new);
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
