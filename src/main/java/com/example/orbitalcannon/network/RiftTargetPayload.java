package com.example.orbitalcannon.network;

import com.example.orbitalcannon.OrbitalCannonMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Authoritative lock and transient presentation feedback; never a fire request. */
public record RiftTargetPayload(int x,int y,int z,int durationTicks,int event) implements CustomPacketPayload {
    public static final int IDLE=0, LOCKED=1, CANCELLED=2, NO_TARGET=3, UNLOADED=4,
        OUT_OF_RANGE=5, BUSY=6, COMMITTED=7, EXPIRED=8;
    public static final Type<RiftTargetPayload> TYPE=new Type<>(Identifier.fromNamespaceAndPath(OrbitalCannonMod.MOD_ID,"rift_target_v2"));
    public static final StreamCodec<RegistryFriendlyByteBuf,RiftTargetPayload> CODEC=StreamCodec.composite(
        ByteBufCodecs.INT,RiftTargetPayload::x,ByteBufCodecs.INT,RiftTargetPayload::y,
        ByteBufCodecs.INT,RiftTargetPayload::z,ByteBufCodecs.INT,RiftTargetPayload::durationTicks,
        ByteBufCodecs.INT,RiftTargetPayload::event,RiftTargetPayload::new);
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
