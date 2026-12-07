package com.example.orbitalcannon.client;

import com.example.orbitalcannon.network.OrbitalBeamPayload;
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
            while(studioKey.consumeClick()){
                if(mc.level!=null && mc.player!=null && mc.gui.screen()==null && mc.gui.overlay()==null)
                    mc.gui.setScreen(new StudioScreen());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(OrbitalBeamPayload.TYPE, (payload, context) ->
                context.client().execute(() -> GpuProbe.receive(payload, context.client().level)));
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
