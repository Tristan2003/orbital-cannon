package com.example.orbitalcannon;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import com.example.orbitalcannon.network.RiftTargetPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Destructive-only two-step targeting. All feedback is HUD-only. */
public class OrbitalRemoteItem extends Item {
    private static final double RANGE=512.0;
    private static final long LOCK_NS=20_000_000_000L;
    private record Lock(ServerLevel level,BlockPos pos,long expires){}
    private static final Map<UUID,Lock> LOCKS=new HashMap<>();
    public OrbitalRemoteItem(Properties properties){super(properties);}
    static void clearState(){LOCKS.clear();}
    static void forget(UUID id){LOCKS.remove(id);}
    private static void feedback(ServerPlayer p,Lock lock,int event,long now){
        if(!ServerPlayNetworking.canSend(p,RiftTargetPayload.TYPE))return;
        int ticks=lock==null?0:(int)Math.max(0,Math.min(400,(lock.expires()-now+49_999_999L)/50_000_000L));
        BlockPos pos=lock==null?BlockPos.ZERO:lock.pos();
        ServerPlayNetworking.send(p,new RiftTargetPayload(pos.getX(),pos.getY(),pos.getZ(),ticks,event));
    }
    private static void tone(ServerLevel level,ServerPlayer player,float pitch,float volume){
        Fx.sound(level,new Vec3(player.getX(),player.getY(),player.getZ()),OrbitalSounds.BEEP,volume,pitch);
    }
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        if(!(level instanceof ServerLevel server)||!(player instanceof ServerPlayer sp))return InteractionResult.SUCCESS;
        UUID id=sp.getUUID();
        long now=System.nanoTime();
        Lock lock=LOCKS.get(id);
        if(lock!=null&&(lock.level()!=server||now-lock.expires()>=0)){
            LOCKS.remove(id);lock=null;
            feedback(sp,null,RiftTargetPayload.EXPIRED,now);
        }
        if(player.isShiftKeyDown()){
            LOCKS.remove(id);
            feedback(sp,null,lock==null?RiftTargetPayload.IDLE:RiftTargetPayload.CANCELLED,now);
            if(lock!=null)tone(server,sp,.64f,.42f);
            return InteractionResult.SUCCESS;
        }
        if(lock==null){
            HitResult hit=player.pick(RANGE,1f,false);
            if(!(hit instanceof BlockHitResult block)||hit.getType()!=HitResult.Type.BLOCK){
                feedback(sp,null,RiftTargetPayload.NO_TARGET,now);tone(server,sp,.53f,.35f);return InteractionResult.FAIL;
            }
            BlockPos hitPos=block.getBlockPos();
            if(!server.hasChunkAt(hitPos)){
                feedback(sp,null,RiftTargetPayload.UNLOADED,now);tone(server,sp,.53f,.35f);return InteractionResult.FAIL;
            }
            BlockPos pos=new BlockPos(hitPos.getX(),server.getHeight(Heightmap.Types.MOTION_BLOCKING,hitPos.getX(),hitPos.getZ()),hitPos.getZ());
            lock=new Lock(server,pos,now+LOCK_NS);
            LOCKS.put(id,lock);
            feedback(sp,lock,RiftTargetPayload.LOCKED,now);tone(server,sp,.8f,1f);
            return InteractionResult.SUCCESS;
        }
        if(sp.distanceToSqr(new Vec3(lock.pos().getX()+.5,lock.pos().getY()+.5,lock.pos().getZ()+.5))>RANGE*RANGE){
            LOCKS.remove(id);feedback(sp,null,RiftTargetPayload.OUT_OF_RANGE,now);tone(server,sp,.53f,.35f);return InteractionResult.FAIL;
        }
        if(!server.hasChunkAt(lock.pos())){
            feedback(sp,lock,RiftTargetPayload.UNLOADED,now);tone(server,sp,.53f,.35f);return InteractionResult.FAIL;
        }
        if(!OrbitalStrike.start(server,lock.pos(),sp)){
            feedback(sp,lock,RiftTargetPayload.BUSY,now);tone(server,sp,.53f,.35f);return InteractionResult.FAIL;
        }
        LOCKS.remove(id);
        feedback(sp,null,RiftTargetPayload.COMMITTED,now);
        int cooldown=StrikeCooldown.readTicks(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir());
        if(cooldown>0)player.getCooldowns().addCooldown(player.getItemInHand(hand),cooldown);
        return InteractionResult.SUCCESS;
    }
}
