package com.example.orbitalcannon.network;
import com.example.orbitalcannon.OrbitalCannonMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
/** Entity-anchored ward state only: no world coordinates or per-segment geometry. */
public record AegisStatePayload(int entityId,int remaining,int strength,int event) implements CustomPacketPayload {
    public static final int UPDATE=0,OPEN=1,HIT=2,CLOSE=3;
    public static final Type<AegisStatePayload> TYPE=new Type<>(Identifier.fromNamespaceAndPath(OrbitalCannonMod.MOD_ID,"aegis_state_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf,AegisStatePayload> CODEC=StreamCodec.composite(
        ByteBufCodecs.INT,AegisStatePayload::entityId,ByteBufCodecs.INT,AegisStatePayload::remaining,
        ByteBufCodecs.INT,AegisStatePayload::strength,ByteBufCodecs.INT,AegisStatePayload::event,AegisStatePayload::new);
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
