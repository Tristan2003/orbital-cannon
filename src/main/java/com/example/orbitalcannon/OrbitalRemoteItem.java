package com.example.orbitalcannon;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import com.example.orbitalcannon.network.RiftTargetPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Destructive-only two-step targeting. Sneak-use cancels the target. */
public class OrbitalRemoteItem extends Item {
    private static final double RANGE = 512.0;
    private record Lock(ServerLevel level, BlockPos pos, long expires) {}
    private static final Map<UUID,Lock> LOCKS = new HashMap<>();
    public OrbitalRemoteItem(Properties properties) { super(properties); }
    static void clearState() { LOCKS.clear(); }
    static void forget(UUID id){LOCKS.remove(id);}
    private static void sendLock(ServerPlayer p,BlockPos pos){
        if(ServerPlayNetworking.canSend(p,RiftTargetPayload.TYPE)){
            ServerPlayNetworking.send(p,pos==null?new RiftTargetPayload(0,0,0,0):new RiftTargetPayload(pos.getX(),pos.getY(),pos.getZ(),400));
        }
    }
    private static void say(Player p,String text) { p.sendSystemMessage(Component.literal(text)); }
    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        UUID id=sp.getUUID();
        long now=System.nanoTime();
        Lock lock=LOCKS.get(id);
        if(lock!=null&&(lock.level()!=server||now-lock.expires()>=0)){ LOCKS.remove(id);sendLock(sp,null);lock=null; }
        if(player.isShiftKeyDown()) {
            if(lock!=null) { LOCKS.remove(id);sendLock(sp,null);say(player,"[RIFT] Target released."); }
            else say(player,"[RIFT] No locked target. Right-click to mark; right-click again to fire. Destructive strike; keep 200 blocks clear.");
            return InteractionResult.SUCCESS;
        }
        if(lock==null) {
            HitResult hit=player.pick(RANGE,1.0F,false);
            if(!(hit instanceof BlockHitResult block)||hit.getType()!=HitResult.Type.BLOCK){say(player,"[RIFT] Aim at a block first.");return InteractionResult.FAIL;}
            BlockPos hitPos=block.getBlockPos();
            if(!server.hasChunkAt(hitPos)){say(player,"[RIFT] Target area not loaded.");return InteractionResult.FAIL;}
            BlockPos p=new BlockPos(hitPos.getX(),server.getHeight(Heightmap.Types.MOTION_BLOCKING,hitPos.getX(),hitPos.getZ()),hitPos.getZ());
            LOCKS.put(id,new Lock(server,p,now+20_000_000_000L));
            sendLock(sp,p);
            say(player,"[RIFT] LOCKED: "+p.getX()+", "+p.getY()+", "+p.getZ()+". Right-click again within 20 seconds to FIRE. Sneak-click to cancel. Destructive; keep 200 blocks clear.");
            Fx.sound(server,new net.minecraft.world.phys.Vec3(sp.getX(),sp.getY(),sp.getZ()),OrbitalSounds.BEEP,1f,.8f);
            return InteractionResult.SUCCESS;
        }
        if(sp.distanceToSqr(new net.minecraft.world.phys.Vec3(lock.pos().getX()+.5,lock.pos().getY()+.5,lock.pos().getZ()+.5))>RANGE*RANGE) {LOCKS.remove(id);sendLock(sp,null);say(player,"[RIFT] Target out of range.");return InteractionResult.FAIL;}
        if(!OrbitalStrike.start(server,lock.pos(),sp)) {say(player,"[RIFT] Strike already active or target area is not loaded.");return InteractionResult.FAIL;}
        LOCKS.remove(id);
        sendLock(sp,null);
        say(player,"[RIFT] STRIKE COMMITTED — impact in 16 seconds.");
        int cooldown=StrikeCooldown.readTicks(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir());
        if(cooldown>0)player.getCooldowns().addCooldown(player.getItemInHand(hand),cooldown);
        return InteractionResult.SUCCESS;
    }
}
