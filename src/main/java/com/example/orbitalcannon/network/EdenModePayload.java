package com.example.orbitalcannon.network;
import com.example.orbitalcannon.OrbitalCannonMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
public record EdenModePayload(int mode) implements CustomPacketPayload{
    public static final Type<EdenModePayload> TYPE=new Type<>(Identifier.fromNamespaceAndPath(OrbitalCannonMod.MOD_ID,"eden_mode_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf,EdenModePayload> CODEC=StreamCodec.of((b,p)->b.writeInt(p.mode()),b->new EdenModePayload(b.readInt()));
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
