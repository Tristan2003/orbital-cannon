package com.example.orbitalcannon.client;

import com.example.orbitalcannon.network.RiftTargetPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;

/** Presentation-only state, never used to authorize a shot. */
final class TargetHudState {
    private static ClientLevel world;
    private static Object player;
    private static BlockPos target;
    private static long expires;
    static void receive(Minecraft mc,RiftTargetPayload p){
        world=mc.level;player=mc.player;
        target=p.durationTicks()>0?new BlockPos(p.x(),p.y(),p.z()):null;
        expires=System.nanoTime()+Math.max(0,Math.min(400,p.durationTicks()))*50_000_000L;
    }
    static void tick(Minecraft mc){
        if(world!=mc.level||player!=mc.player||System.nanoTime()-expires>=0){
            target=null;world=mc.level;player=mc.player;
        }
    }
    static BlockPos target(){return target;}
    static double remaining(){return target==null?0:Math.max(0,(expires-System.nanoTime())/1e9);}
    private TargetHudState(){}
}
