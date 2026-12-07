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
    private record Column(int dx,int dz,int depth) {}
    private final List<Column> carve=new ArrayList<>();
    private int age, cursor, columnY, columnBottom, removed, skippedColumns;
    private boolean columnStarted, terrainReported;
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
    private void planCrater(){
        if(!breach)return;
        // Store columns, not hundreds of thousands of individual block positions.
        int r=RiftShape.RADIUS;
        for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){
            int depth=RiftShape.depth(dx,dz);
            if(depth>0)carve.add(new Column(dx,dz,depth));
        }
        carve.sort(java.util.Comparator.comparingInt(c->c.dx()*c.dx()+c.dz()*c.dz()));
    }
    private void carveBatch(){
        if(cursor>=carve.size())return;
        for(int budget=RiftShape.STEP_BUDGET;budget>0&&cursor<carve.size();budget--){
            Column c=carve.get(cursor);
            int x=ground.getX()+c.dx(),z=ground.getZ()+c.dz();
            // Never generate or force-load chunks. Skip only the unavailable column.
            if(!level.hasChunkAt(new BlockPos(x,ground.getY(),z))){
                skippedColumns++;cursor++;columnStarted=false;continue;
            }
            if(!columnStarted){
                // WORLD_SURFACE includes non-solid vegetation above the motion-blocking surface.
                // Snapshot both heights before modifying this column. Extra vegetation must
                // not consume the original terrain-depth allowance.
                int surface=level.getHeight(Heightmap.Types.WORLD_SURFACE,x,z);
                int terrain=level.getHeight(Heightmap.Types.MOTION_BLOCKING,x,z);
                columnY=RiftShape.columnTop(surface,terrain);
                columnBottom=RiftShape.columnBottom(terrain,RiftShape.excavationDepth(c.dx(),c.dz(),terrain,level.getMinY()),level.getMinY());
                columnStarted=true;
            }
            if(columnY<columnBottom){
                cursor++;columnStarted=false;continue;
            }
            BlockPos p=new BlockPos(x,columnY--,z);
            var state=level.getBlockState(p);
            if(!state.isAir()&&!state.is(Blocks.BEDROCK)&&level.setBlock(p,Blocks.AIR.defaultBlockState(),FLAGS))removed++;
            if(columnY<columnBottom){
                cursor++;columnStarted=false;
            }
        }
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
            planCrater();
        }
        if(d>=0&&breach){
            carveBatch();
            if(cursor>=carve.size()&&!terrainReported){
                terrainReported=true;
                announce("RIFT | "+removed+" blocks removed; "+skippedColumns+" unavailable columns skipped");
            }
        }
        if(age%10==0){String phase=age<40?"SEALING":age<145?"OPENING THE RIFT":age<215?"EVENT HORIZON":age<CHARGE_TICKS?"SINGULARITY CROSSING":d<60?"COLLAPSE":breach&&cursor<carve.size()?"TERRAIN COLLAPSE":"AFTERMATH";
            if(!terrainReported)announce(String.format(Locale.ROOT,"RIFT // %s // %s%s",breach?"BREACH":"ECHO",phase,age<CHARGE_TICKS?String.format(Locale.ROOT," // %.1fs",-d/20.0):""));}
        age++;
        if(d>=AFTER_TICKS&&(!breach||cursor>=carve.size()))return true;
        return false;
    }
}
