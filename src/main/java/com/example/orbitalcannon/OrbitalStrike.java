package com.example.orbitalcannon;

import com.example.orbitalcannon.network.OrbitalBeamPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Event Horizon: opening, crossing, collapse. No forced camera or continuous laser. */
public final class OrbitalStrike {
    public static final int CHARGE_TICKS=240, PORTAL_HEIGHT=160, AFTER_TICKS=160;
    private static final int FLAGS=Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE|Block.UPDATE_SUPPRESS_DROPS;
    private static final List<OrbitalStrike> ACTIVE=new ArrayList<>();
    private final ServerLevel level;
    private final BlockPos ground;
    private final Vec3 center;
    private final boolean breach;
    private record CutColumn(int x,int z,int top) {}
    private int age, removed, skippedColumns;
    private OrbitalStrike(ServerLevel level,BlockPos ground,boolean breach){
        this.level=level;this.ground=ground;this.breach=breach;
        center=new Vec3(ground.getX()+.5,ground.getY(),ground.getZ()+.5);
    }
    public static boolean start(ServerLevel level,BlockPos hit,ServerPlayer shooter,boolean breach){
        if(!ACTIVE.isEmpty()||!level.hasChunkAt(hit))return false;
        int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING,hit.getX(),hit.getZ());
        BlockPos ground=new BlockPos(hit.getX(),y,hit.getZ());
        OrbitalStrike s=new OrbitalStrike(level,ground,breach);
        ACTIVE.add(s);return true;
    }
    public static void tickAll(){ACTIVE.removeIf(OrbitalStrike::tick);}
    public static void clear(){ACTIVE.clear();OrbitalRemoteItem.clearState();}
    private void announce(String msg){
        for(ServerPlayer p:level.players())if(p.distanceToSqr(center)<512*512)p.connection.send(new ClientboundSetActionBarTextPacket(Component.literal(msg)));
    }
    private void sound(net.minecraft.sounds.SoundEvent s,float volume,float pitch){Fx.sound(level,center,s,volume,pitch);}
    /** Complete the small circular cut in this impact tick, without generating chunks.
     * Snapshot column heights before the first mutation. Bedrock remains intact. */
    private void excavateImmediately(){
        if(!breach)return;
        var columns=new ArrayList<CutColumn>();
        int minY=level.getMinY();
        for(int dx=-RiftShape.RADIUS;dx<=RiftShape.RADIUS;dx++){
            for(int dz=-RiftShape.RADIUS;dz<=RiftShape.RADIUS;dz++){
                if(!RiftShape.contains(dx,dz))continue;
                int x=ground.getX()+dx,z=ground.getZ()+dz;
                if(!level.hasChunkAt(new BlockPos(x,ground.getY(),z))){
                    skippedColumns++;continue;
                }
                int surface=level.getHeight(Heightmap.Types.WORLD_SURFACE,x,z);
                int terrain=level.getHeight(Heightmap.Types.MOTION_BLOCKING,x,z);
                columns.add(new CutColumn(x,z,RiftShape.columnTop(surface,terrain)));
            }
        }
        BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();
        var air=Blocks.AIR.defaultBlockState();
        for(CutColumn column:columns){
            for(int y=column.top();y>=minY;y--){
                pos.set(column.x(),y,column.z());
                var state=level.getBlockState(pos);
                if(!state.isAir()&&!state.is(Blocks.BEDROCK)&&level.setBlock(pos,air,FLAGS))removed++;
            }
        }
        announce("RIFT | "+removed+" blocks removed; "+skippedColumns+" unavailable columns skipped");
    }
    /** Run vanilla server commands at the strike centre, not the shooter's location.
     * Vanilla selectors use a three-dimensional distance and the current dimension. */
    private void impactCommand(String command){
        var server=level.getServer();
        var source=server.createCommandSourceStack().withLevel(level).withPosition(center).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source,command);
    }
    private void affectEntities(){
        if(!breach)return;
        // Include players and the shooter; no immunity from armour or health.
        // Apply the status effects after the kill, to surviving players in the outer zone.
        impactCommand("kill @e[distance=..30]");
        impactCommand("effect give @a[distance=..50] minecraft:darkness 5 0 true");
        impactCommand("effect give @a[distance=..50] minecraft:nausea 8 0 true");
        impactCommand("effect give @a[distance=..50] minecraft:slowness 10 1 true");
        impactCommand("effect give @a[distance=..50] minecraft:weakness 15 0 true");
    }
    private boolean tick(){
        int d=age-CHARGE_TICKS;
        if(age==0){
            var packet=new OrbitalBeamPayload(ground.getX(),ground.getY(),ground.getZ(),ground.getY()+PORTAL_HEIGHT,CHARGE_TICKS);
            for(ServerPlayer p:level.players())if(ServerPlayNetworking.canSend(p,OrbitalBeamPayload.TYPE))ServerPlayNetworking.send(p,packet);
            // Visuals are exclusively client-rendered; no legacy display entities.
            sound(OrbitalSounds.CHARGE,10f,.75f);
        }
        if(age==40)sound(OrbitalSounds.HUM,10f,.65f);
        if(age==180)sound(OrbitalSounds.HUM,12f,.85f);
        if(age==215)sound(OrbitalSounds.BEEP,9f,.55f);
        if(age==CHARGE_TICKS){
            sound(OrbitalSounds.BLAST,35f,.7f);Fx.sound(level,center,SoundEvents.WARDEN_SONIC_BOOM,18f,.6f);
            affectEntities();
            excavateImmediately();
        }
        if(age%10==0){String phase=age<40?"SEALING":age<145?"OPENING THE RIFT":age<215?"EVENT HORIZON":age<CHARGE_TICKS?"SINGULARITY CROSSING":d<60?"COLLAPSE":"AFTERMATH";
            if(!(breach&&d==0))announce(String.format(Locale.ROOT,"RIFT // %s // %s%s",breach?"BREACH":"ECHO",phase,age<CHARGE_TICKS?String.format(Locale.ROOT," // %.1fs",-d/20.0):""));}
        age++;
        if(d>=AFTER_TICKS)return true;
        return false;
    }
}
