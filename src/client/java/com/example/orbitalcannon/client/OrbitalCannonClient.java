package com.example.orbitalcannon.client;

import com.example.orbitalcannon.network.OrbitalBeamPayload;
import com.example.orbitalcannon.network.RiftTargetPayload;
import com.example.orbitalcannon.LockedPreset;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.levelgen.Heightmap;
import java.util.Locale;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class OrbitalCannonClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        GpuProbe.initialize(RenderSettings.load());
        var studioKey=KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.orbitalcannon.studio",InputConstants.Type.KEYBOARD,InputConstants.KEY_F8,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("orbitalcannon","studio"))));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            TargetHudState.tick(mc);
            while(studioKey.consumeClick()){
                if(mc.level!=null && mc.player!=null && mc.gui.screen()==null && mc.gui.overlay()==null)
                    mc.gui.setScreen(new StudioScreen());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(OrbitalBeamPayload.TYPE, (payload, context) ->
                context.client().execute(() -> GpuProbe.receive(payload, context.client().level)));
        ClientPlayNetworking.registerGlobalReceiver(RiftTargetPayload.TYPE,(payload,context)->
                context.client().execute(()->TargetHudState.receive(context.client(),payload)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("orbitalcannon","target_hud"),(g,delta)->{
            Minecraft mc=Minecraft.getInstance();
            if(mc.player==null||mc.level==null||mc.gui.screen()!=null||mc.gui.overlay()!=null
                    ||!GpuProbe.holdingRemote(mc)||GpuProbe.realStrike()||GpuProbe.blackoutVisible())return;
            BlockPos pos=TargetHudState.target();
            boolean locked=pos!=null;
            if(!locked){
                var hit=mc.player.pick(512,1f,false);
                if(hit instanceof BlockHitResult block&&hit.getType()==HitResult.Type.BLOCK){
                    var bp=block.getBlockPos();
                    if(mc.level.hasChunkAt(bp))pos=new BlockPos(bp.getX(),mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING,bp.getX(),bp.getZ()),bp.getZ());
                }
            }
            int w=g.guiWidth(),h=g.guiHeight(),cx=w/2,cy=h/2;
            int accent=locked?0xFFFFD8A2:0xFFB5D9E8;
            // Compact brackets around the vanilla crosshair. Animate inward
            // briefly on authoritative lock, then remain steady.
            int gap=locked?10+(int)(8*Math.max(0,(TargetHudState.remaining()-19.5)/.5)):18;
            for(int sx:new int[]{-1,1})for(int sy:new int[]{-1,1}){
                int x=cx+sx*gap,y=cy+sy*gap;
                g.fill(Math.min(x,x+sx*7),y,Math.max(x,x+sx*7)+1,y+1,accent);
                g.fill(x,Math.min(y,y+sy*7),x+1,Math.max(y,y+sy*7)+1,accent);
            }
            int panelW=Math.min(210,w-12),left=(w-panelW)/2,top=Math.min(cy+28,h-88);
            if(top<0)return;
            g.fill(left,top,left+panelW,top+63,0xD9101720);
            g.fill(left,top,left+panelW,top+1,accent);
            g.text(mc.font,locked?"RIFT // TARGET LOCKED":"RIFT // TARGET ACQUISITION",left+5,top+5,accent,true);
            if(pos==null){
                g.text(mc.font,"Aim at a loaded block",left+5,top+20,0xFFBBC7D0,true);
                g.text(mc.font,"Right-click to lock",left+5,top+34,0xFFBBC7D0,true);
                return;
            }
            double dx=mc.player.getX()-pos.getX()-.5,dy=mc.player.getY()-pos.getY(),dz=mc.player.getZ()-pos.getZ()-.5;
            double horizontal=Math.hypot(dx,dz),distance=Math.sqrt(dx*dx+dy*dy+dz*dz);
            g.text(mc.font,String.format(Locale.ROOT,"%d / %d / %d  |  %.0fm",pos.getX(),pos.getY(),pos.getZ(),distance),left+5,top+17,0xFFE6EEF2,true);
            String warning=horizontal<=30?"LETHAL COLUMN — MOVE AWAY":distance<=200?"GRAVITY ZONE — MOVE AWAY":"OUTSIDE KNOWN EFFECT ZONE";
            g.text(mc.font,warning,left+5,top+30,horizontal<=30||distance<=200?0xFFFF7777:0xFFAED3BA,true);
            g.text(mc.font,locked?String.format(Locale.ROOT,"FIRE / CANCEL   %.1fs",TargetHudState.remaining()):"LOCK  |  20m cut / bedrock ON",left+5,top+43,accent,true);
            if(locked)g.fill(left+5,top+57,left+5+(int)((panelW-10)*TargetHudState.remaining()/20.),top+60,accent);
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("orbitalcannon", "cinematic_hud"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || !GpuProbe.realStrike() || GpuProbe.blackoutVisible()) return;
            if (GpuProbe.realStrike()) {
                int w=g.guiWidth(), h=g.guiHeight(), cx=w/2, cy=h/2;
                int tint=GpuProbe.impactTint();
                if(tint>0&&!GpuProbe.blackoutVisible())g.fill(0,0,w,h,(tint<<24)|0xFFD3A0);
                // Status during ordinary world rendering; final cinematic composite hides it.
                g.fill(0,0,w,2,0xCCB67537);g.fill(0,h-2,w,h,0xCCB67537);
                g.fill(cx-62,h-62,cx+62,h-59,0xBB25142F);
                g.fill(cx-62,h-62,cx-62+(int)(124*GpuProbe.progress()),h-59,0xFFF3AE64);
                g.text(mc.font,"EVENT HORIZON",cx-42,h-75,0xFFFFCB87,true);
            }
        });
    }
}
