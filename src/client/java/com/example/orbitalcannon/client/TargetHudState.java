package com.example.orbitalcannon.client;

import com.example.orbitalcannon.network.RiftTargetPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.levelgen.Heightmap;

/** Presentation-only state, scoped to a single world/player. */
final class TargetHudState {
    private static ClientLevel world;
    private static Object player;
    private static BlockPos target,aim;
    private static long expires,lockStarted,eventStarted;
    private static int event;
    static void receive(Minecraft mc,RiftTargetPayload p){
        if(world!=mc.level||player!=mc.player)reset(mc);
        long now=System.nanoTime();
        BlockPos next=p.durationTicks()>0?new BlockPos(p.x(),p.y(),p.z()):null;
        if(next!=null&&(target==null||!next.equals(target)||p.event()==RiftTargetPayload.LOCKED))lockStarted=now;
        target=next;
        expires=now+Math.max(0,Math.min(400,p.durationTicks()))*50_000_000L;
        event=p.event();eventStarted=now;
    }
    private static void reset(Minecraft mc){
        world=mc.level;player=mc.player;target=null;aim=null;expires=0;lockStarted=0;
        event=RiftTargetPayload.IDLE;eventStarted=0;
    }
    static void tick(Minecraft mc){
        if(world!=mc.level||player!=mc.player){reset(mc);return;}
        if(target!=null&&System.nanoTime()-expires>=0){
            target=null;event=RiftTargetPayload.EXPIRED;eventStarted=System.nanoTime();
        }
    }
    static BlockPos target(){return target;}
    static BlockPos displayTarget(){return target!=null?target:aim;}
    static void updateAim(Minecraft mc){
        aim=null;
        if(mc.level==null||mc.player==null||!GpuProbe.holdingRemote(mc)||target!=null)return;
        var hit=mc.player.pick(512,1f,false);
        if(hit instanceof BlockHitResult block&&hit.getType()==HitResult.Type.BLOCK){
            var bp=block.getBlockPos();
            if(mc.level.hasChunkAt(bp))
                aim=new BlockPos(bp.getX(),mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING,bp.getX(),bp.getZ()),bp.getZ());
        }
    }
    static double remaining(){return target==null?0:Math.max(0,(expires-System.nanoTime())/1e9);}
    static double lockAge(){return target==null?0:Math.max(0,(System.nanoTime()-lockStarted)/1e9);}
    static double feedbackAge(){return eventStarted==0?Double.POSITIVE_INFINITY:Math.max(0,(System.nanoTime()-eventStarted)/1e9);}
    static int feedback(){return feedbackAge()<2.?event:RiftTargetPayload.IDLE;}
    static boolean error(){int e=feedback();return e==RiftTargetPayload.NO_TARGET||e==RiftTargetPayload.UNLOADED||e==RiftTargetPayload.OUT_OF_RANGE||e==RiftTargetPayload.BUSY;}
    private TargetHudState(){}
}
