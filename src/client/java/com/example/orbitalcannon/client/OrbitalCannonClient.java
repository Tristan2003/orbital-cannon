package com.example.orbitalcannon.client;

import com.example.orbitalcannon.network.OrbitalBeamPayload;
import com.example.orbitalcannon.network.RiftTargetPayload;
import net.minecraft.core.BlockPos;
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
            TargetHudState.updateAim(mc);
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
            BlockPos pos=TargetHudState.displayTarget();
            boolean locked=TargetHudState.target()!=null;
            int w=g.guiWidth(),h=g.guiHeight(),cx=w/2,cy=h/2;
            // Reference: transparent green scan sweeps across the world, with
            // crisp horizontal edges and pale illuminated target geometry.
            // No opaque panel or added crosshair over the vanilla one.
            if(locked){
                double elapsed=20.-TargetHudState.remaining();
                double scan=Math.max(0.,Math.min(1.,elapsed/1.15));
                int edge=(int)(scan*h);
                int tint=0x2221C96A;
                if(edge>0)g.fill(0,0,w,edge,tint);
                if(scan<1.){
                    int half=Math.max(5,h/22);
                    int lo=Math.max(0,edge-half),hi=Math.min(h,edge+half);
                    if(hi>lo){
                        g.fill(0,lo,w,hi,0x4430EB75);
                        g.fill(0,lo,w,Math.min(hi,lo+1),0xCC26CE62);
                        g.fill(0,Math.max(lo,hi-1),w,hi,0xCC26CE62);
                    }
                }
            }
            // Retain concise safety/status text near the hotbar, not a panel.
            if(locked&&pos!=null){
                double dx=mc.player.getX()-pos.getX()-.5,dy=mc.player.getY()-pos.getY(),dz=mc.player.getZ()-pos.getZ()-.5;
                double horizontal=Math.hypot(dx,dz),distance=Math.sqrt(dx*dx+dy*dy+dz*dz);
                String status=String.format(Locale.ROOT,"LOCKED  %d / %d / %d   %.0fm   %.1fs",pos.getX(),pos.getY(),pos.getZ(),distance,TargetHudState.remaining());
                g.text(mc.font,status,Math.max(3,cx-mc.font.width(status)/2),Math.max(3,h-65),0xFFD2FFD8,true);
                String warning=horizontal<=30?"LETHAL COLUMN":distance<=200?"GRAVITY ZONE":"FIRE / SNEAK TO CANCEL";
                g.text(mc.font,warning,Math.max(3,cx-mc.font.width(warning)/2),Math.max(14,h-53),horizontal<=30||distance<=200?0xFFFF7777:0xFFD2FFD8,true);
            }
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
