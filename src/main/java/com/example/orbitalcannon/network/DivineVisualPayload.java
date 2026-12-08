package com.example.orbitalcannon.network;
import com.example.orbitalcannon.OrbitalCannonMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
/** Server-authoritative visual event or one swept projectile segment. */
public record DivineVisualPayload(int header,int ax,int ay,int az,int bx,int by,int bz,int ownerId) implements CustomPacketPayload {
    public static final int BLADE=0,SCYTHE=1,FLIGHT=2,IMPACT=3,CANCEL=4;
    public static final Type<DivineVisualPayload> TYPE=new Type<>(Identifier.fromNamespaceAndPath(OrbitalCannonMod.MOD_ID,"divine_visual_v2"));
    public static final StreamCodec<RegistryFriendlyByteBuf,DivineVisualPayload> CODEC=StreamCodec.of(
        (buf,p)->{buf.writeInt(p.header());buf.writeInt(p.ax());buf.writeInt(p.ay());buf.writeInt(p.az());buf.writeInt(p.bx());buf.writeInt(p.by());buf.writeInt(p.bz());buf.writeInt(p.ownerId());},
        buf->new DivineVisualPayload(buf.readInt(),buf.readInt(),buf.readInt(),buf.readInt(),buf.readInt(),buf.readInt(),buf.readInt(),buf.readInt()));
    public int kind(){return header&7;}
    public int id(){return header>>>3;}
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}
