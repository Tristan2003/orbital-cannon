package com.example.orbitalcannon;

import com.example.orbitalcannon.network.OrbitalBeamPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Event Horizon: opening, crossing, collapse. No forced camera or continuous laser. */
public final class OrbitalStrike {
    public static final int CHARGE_TICKS=StrikeTimeline.IMPACT, PORTAL_HEIGHT=160, AFTER_TICKS=160;
    private static final int FLAGS=Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE|Block.UPDATE_SUPPRESS_DROPS;
    private static final List<OrbitalStrike> ACTIVE=new ArrayList<>();
    private final ServerLevel level;
    private final BlockPos ground;
    private final Vec3 center;
    private final boolean breach;
    private final OrbitalAudio audio;
    private final int radiusTenths;
    private final boolean destroyBedrock;
    private final GravityField.Settings gravity;
    private record CutColumn(int x,int z,int top) {}
    private int age, removed, skippedColumns;
    private OrbitalStrike(ServerLevel level,BlockPos ground,boolean breach){
        this.level=level;this.ground=ground;this.breach=breach;
        center=new Vec3(ground.getX()+.5,ground.getY(),ground.getZ()+.5);
        var config=net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
        radiusTenths=StrikeRadius.read(config);
        destroyBedrock=BedrockDestruction.read(config);
        gravity=GravityField.read(config);
        audio=new OrbitalAudio(level,center,radiusTenths/10.0);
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
    /** Complete the configured circular cut in this impact tick, without generating chunks.
     * Snapshot column heights before the first mutation. Bedrock removal is opt-in. */
    private void excavateImmediately(){
        if(!breach)return;
        var columns=new ArrayList<CutColumn>();
        int minY=level.getMinY();
        int extent=(radiusTenths+9)/10;
        for(int dx=-extent;dx<=extent;dx++){
            for(int dz=-extent;dz<=extent;dz++){
                if(!RiftShape.contains(dx,dz,radiusTenths))continue;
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
                if(BedrockDestruction.canRemove(state.isAir(),state.is(Blocks.BEDROCK),destroyBedrock)&&level.setBlock(pos,air,FLAGS))removed++;
            }
        }
        announce("RIFT | radius "+(radiusTenths/10.0)+" | "+removed+" blocks removed; "+skippedColumns+" unavailable columns skipped");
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
        // Select only loaded entities in the strike's dimension. Ignore Y,
        // so the lethal cylinder extends both above and below the strike.
        // Snapshot first: killing entities may mutate the entity collection.
        var victims=new ArrayList<Entity>();
        for(var entity:level.getAllEntities()){
            if(entity.isAlive()&&ImpactZone.lethal(entity.getX()-center.x,entity.getZ()-center.z))
                victims.add(entity);
        }
        for(Entity entity:victims)if(entity.isAlive())entity.kill(level);
        // The outer status-effect zone remains a true 3D radius. Effects
        // apply to surviving players after the lethal impact.
        String players="@a[distance=.."+ImpactZone.EFFECT_RADIUS+"]";
        impactCommand("effect give "+players+" minecraft:darkness 5 0 true");
        impactCommand("effect give "+players+" minecraft:nausea 8 0 true");
        impactCommand("effect give "+players+" minecraft:slowness 10 1 true");
        impactCommand("effect give "+players+" minecraft:weakness 15 0 true");
    }
    private void attractEntities(){
        if(!breach||gravity.strength()<=0||age<40||age>=StrikeTimeline.IMPACT)return;
        // One loaded-entity scan for both localized effects. No skipped
        // entity ticks, chunk tickets, teleporting, or persistent modifiers.
        for(Entity entity:level.getAllEntities()){
            if(!entity.isAlive()||entity.isSpectator()||entity.isPassenger())continue;
            double dx=entity.getX()-center.x,dy=entity.getY()-center.y,dz=entity.getZ()-center.z;
            double distanceSquared=dx*dx+dy*dy+dz*dz;
            if(distanceSquared>=gravity.radius()*gravity.radius())continue;
            var v=entity.getDeltaMovement();
            // Slow ordinary motion first, then add the existing gravity
            // steering. This keeps the singularity's pull active during
            // convergence, while movement becomes nearly still in the hold.
            double rate=TimeDilation.rate(age,Math.sqrt(distanceSquared),gravity.radius());
            double vx=v.x*rate,vy=v.y*rate,vz=v.z*rate;
            var a=GravityField.force(gravity,age,dx,dy,dz,vx,vy,vz,radiusTenths/10.);
            double ax=vx-v.x+a.x(),ay=vy-v.y+a.y(),az=vz-v.z+a.z();
            if(Math.abs(ax)+Math.abs(ay)+Math.abs(az)<1e-7)continue;
            entity.push(ax,ay,az);
            // Player motion is locally simulated; explicitly synchronize the
            // authoritative pull rather than relying on ordinary mob tracking.
            if(entity instanceof ServerPlayer player)
                player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
    }
    private boolean tick(){
        int d=age-CHARGE_TICKS;
        if(age==0){
            var packet=new OrbitalBeamPayload(ground.getX(),ground.getY(),ground.getZ(),ground.getY()+PORTAL_HEIGHT,CHARGE_TICKS,radiusTenths);
            for(ServerPlayer p:level.players())if(ServerPlayNetworking.canSend(p,OrbitalBeamPayload.TYPE))ServerPlayNetworking.send(p,packet);
            // Visuals are exclusively client-rendered; no legacy display entities.
        }
        audio.tick(age,CHARGE_TICKS);
        attractEntities();
        if(age==CHARGE_TICKS){
            affectEntities();
            excavateImmediately();
        }
        if(age%10==0){String phase=age<40?"SEALING":age<145?"OPENING THE RIFT":age<215?"EVENT HORIZON":age<StrikeTimeline.FORMATION?"SINGULARITY CROSSING":age<CHARGE_TICKS?"SILENT HORIZON":d<60?"COLLAPSE":"AFTERMATH";
            if(!StrikeTimeline.silent(age,CHARGE_TICKS)&&!(breach&&d==0))announce(String.format(Locale.ROOT,"RIFT // %s // %s%s",breach?"BREACH":"ECHO",phase,age<CHARGE_TICKS?String.format(Locale.ROOT," // %.1fs",-d/20.0):""));}
        age++;
        if(d>=AFTER_TICKS)return true;
        return false;
    }
}
