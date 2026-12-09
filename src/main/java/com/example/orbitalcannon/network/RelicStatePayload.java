package com.example.orbitalcannon.network;
import com.example.orbitalcannon.OrbitalCannonMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
/** Owner-only presentation feedback, never a client cast request. */
public record RelicStatePayload(int kind,int castId,int age,int duration,int event) implements CustomPacketPayload {
    public static final int ACTIVE=0, FINISHED=1, CANCELLED=2, BUSY=3, NO_TARGET=4, UNLOADED=5;
    public static final Type<RelicStatePayload> TYPE=new Type<>(Identifier.fromNamespaceAndPath(OrbitalCannonMod.MOD_ID,"relic_state_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf,RelicStatePayload> CODEC=StreamCodec.composite(
        ByteBufCodecs.INT,RelicStatePayload::kind,ByteBufCodecs.INT,RelicStatePayload::castId,
        ByteBufCodecs.INT,RelicStatePayload::age,ByteBufCodecs.INT,RelicStatePayload::duration,
        ByteBufCodecs.INT,RelicStatePayload::event,RelicStatePayload::new);
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
