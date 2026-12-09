package com.example.orbitalcannon.network;
import com.example.orbitalcannon.OrbitalCannonMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
/** Intent only. No target, damage, position or weapon supplied by the client. */
public record RelicAttackPayload(int intent) implements CustomPacketPayload {
    public static final Type<RelicAttackPayload> TYPE=new Type<>(Identifier.fromNamespaceAndPath(OrbitalCannonMod.MOD_ID,"relic_attack_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf,RelicAttackPayload> CODEC=StreamCodec.composite(
        ByteBufCodecs.INT,RelicAttackPayload::intent,RelicAttackPayload::new);
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
