package com.example.orbitalcannon;

import com.example.orbitalcannon.network.OrbitalBeamPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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
    private final OrbitalAudio audio;
    private final int radiusTenths;
    private final boolean destroyBedrock;
    private final GravityField.Settings gravity;
    private record CutColumn(int x,int z,int top) {}
    private int age, removed, skippedColumns;
    private final List<BlockPos> emergencyFooting=new ArrayList<>();
    private OrbitalStrike(ServerLevel level,BlockPos ground){
        this.level=level;this.ground=ground;
        center=new Vec3(ground.getX()+.5,ground.getY(),ground.getZ()+.5);
        var config=net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
        radiusTenths=StrikeRadius.read(config);
        destroyBedrock=BedrockDestruction.read(config);
        gravity=GravityField.read(config);
        audio=new OrbitalAudio(level,center,radiusTenths/10.0);
    }
    public static boolean start(ServerLevel level,BlockPos hit,ServerPlayer shooter){
        if(!ACTIVE.isEmpty()||!level.hasChunkAt(hit))return false;
        int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING,hit.getX(),hit.getZ());
        BlockPos ground=new BlockPos(hit.getX(),y,hit.getZ());
        OrbitalStrike s=new OrbitalStrike(level,ground);
        ACTIVE.add(s);return true;
    }
    public static void tickAll(){ACTIVE.removeIf(OrbitalStrike::tick);}
    public static void clear(){ACTIVE.clear();OrbitalRemoteItem.clearState();}
    /** Complete the configured circular cut in this impact tick, without generating chunks.
     * Snapshot column heights before the first mutation. Bedrock removal is opt-in. */
    private void excavateImmediately(){
        var columns=new ArrayList<CutColumn>();
        int minY=level.getMinY();
        int extent=(radiusTenths+9)/10;
        for(int dx=-extent;dx<=extent;dx++){
            for(int dz=-extent;dz<=extent;dz++){
                if(!RiftShape.contains(dx,dz,radiusTenths))continue;
                int x=ground.getX()+dx,z=ground.getZ()+dz;
                // Last-resort support if no safe loaded extraction point exists.
                if(emergencyFooting.stream().anyMatch(pos->Math.abs(pos.getX()-x)<=1&&Math.abs(pos.getZ()-z)<=1))continue;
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
        org.slf4j.LoggerFactory.getLogger("OrbitalCannon/Impact").info("Rift radius {}, removed {} blocks, skipped {} unavailable columns",radiusTenths/10.0,removed,skippedColumns);
    }
    /** Run vanilla server commands at the strike centre, not the shooter's location.
     * Vanilla selectors use a three-dimensional distance and the current dimension. */
    private void impactCommand(String command){
        var server=level.getServer();
        var source=server.createCommandSourceStack().withLevel(level).withPosition(center).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source,command);
    }
    private void affectEntities(){
        // Select only loaded entities in the strike's dimension. Ignore Y,
        // so the lethal cylinder extends both above and below the strike.
        // Snapshot first: killing entities may mutate the entity collection.
        var victims=new ArrayList<Entity>();
        for(var entity:level.getAllEntities()){
            if(entity.isAlive()&&!(entity instanceof LivingEntity living&&RiftArmor.fullSet(living))
                &&ImpactZone.lethal(entity.getX()-center.x,entity.getZ()-center.z))
                victims.add(entity);
        }
        for(Entity entity:victims)if(entity.isAlive())entity.kill(level);
        // The outer status-effect zone remains a true 3D radius. Effects
        // apply to surviving players after the lethal impact.
        for(ServerPlayer player:level.players()){
            if(!player.isAlive()||RiftArmor.fullSet(player)||player.distanceToSqr(center)>ImpactZone.EFFECT_RADIUS*ImpactZone.EFFECT_RADIUS)continue;
            String target=player.getUUID().toString();
            impactCommand("effect give "+target+" minecraft:darkness 5 0 true");
            impactCommand("effect give "+target+" minecraft:nausea 8 0 true");
            impactCommand("effect give "+target+" minecraft:slowness 10 1 true");
            impactCommand("effect give "+target+" minecraft:weakness 15 0 true");
        }
    }
    private void protectFooting(){
        for(ServerPlayer p:level.players()){
            if(!p.isAlive()||p.isSpectator()||!RiftArmor.fullSet(p))continue;
            if(!RiftRescue.extract(level,p,ground,radiusTenths/10.)){
                emergencyFooting.add(p.blockPosition());
                p.resetFallDistance();
            }
        }
    }
    private void attractEntities(){
        if(gravity.strength()<=0||age<40||age>=StrikeTimeline.IMPACT)return;
        boolean hold=age>=StrikeTimeline.FORMATION;
        // Precompute moving orb centres once per tick, never per entity.
        var field=GravityField.frame(age,radiusTenths/10.);
        double reach=gravity.radius(),reachSquared=reach*reach;
        for(Entity entity:level.getAllEntities()){
            if(!entity.isAlive()||entity.isSpectator()||entity.isPassenger())continue;
            double dx=entity.getX()-center.x,dy=entity.getY()-center.y,dz=entity.getZ()-center.z;
            double distanceSquared=dx*dx+dy*dy+dz*dz;
            if(distanceSquared>=reachSquared)continue;
            if(entity instanceof LivingEntity living&&RiftArmor.fullSet(living)){
                if(age%20==0&&!hold)CelestialArsenal.shield(level,living);
                continue;
            }
            var v=entity.getDeltaMovement();
            // Retain the original 200-block time-dilation range independently
            // of the newly expanded 500-block physical gravity field.
            double rate=TimeDilation.rate(age,Math.sqrt(distanceSquared),ImpactZone.EFFECT_RADIUS);
            double ax,ay,az;
            if(hold){
                // No new orbital steering during the four-second blackout.
                // Ordinary physics remains active and momentum is damped
                // only in the original time-dilation zone.
                ax=v.x*(rate-1);ay=v.y*(rate-1);az=v.z*(rate-1);
            }else{
                int bx=(int)Math.floor(entity.getX()),bz=(int)Math.floor(entity.getZ());
                double surfaceY=dy;
                if(level.hasChunkAt(new BlockPos(bx,(int)Math.floor(entity.getY()),bz)))
                    surfaceY=level.getHeight(Heightmap.Types.MOTION_BLOCKING,bx,bz)-center.y;
                var a=GravityField.force(gravity,field,entity.getUUID().hashCode(),dx,dy,dz,v.x,v.y,v.z,surfaceY,rate);
                ax=a.x();ay=a.y();az=a.z();
            }
            if(Math.abs(ax)+Math.abs(ay)+Math.abs(az)<1e-7)continue;
            entity.push(ax,ay,az);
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
            protectFooting();
            affectEntities();
            excavateImmediately();
        }
        age++;
        if(d>=AFTER_TICKS)return true;
        return false;
    }
}
