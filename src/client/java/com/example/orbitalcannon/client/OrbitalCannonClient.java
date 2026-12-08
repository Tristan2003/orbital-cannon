package com.example.orbitalcannon.client;

import com.example.orbitalcannon.network.OrbitalBeamPayload;
import com.example.orbitalcannon.network.CelestialVisualPayload;
import com.example.orbitalcannon.network.CelestialBoltPayload;
import com.example.orbitalcannon.network.RiftTargetPayload;
import com.example.orbitalcannon.LockedPreset;
import net.minecraft.core.BlockPos;
import java.util.Locale;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class OrbitalCannonClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        var settings=RenderSettings.load();
        GpuProbe.initialize(settings);
        CelestialGpu.initialize(settings);
        SeraphArmorRenderer.register();
        EdenAppleRenderer.register();
        EdenPolygonSpecialRenderer.register();
        if(settings.mode()!=RenderSettings.Mode.VANILLA)EdenPlasmaRenderer.register();
        WeaponMeshRenderer.register(); // Optional Blender polygon preview packs.
        RelicTooltips.register();
        RelicPreferences.load();
        ClientPlayNetworking.registerGlobalReceiver(com.example.orbitalcannon.network.RelicStatePayload.TYPE,(payload,context)->
                context.client().execute(()->RelicPresentation.receive(context.client(),payload)));
        ClientPlayNetworking.registerGlobalReceiver(CelestialVisualPayload.TYPE,(payload,context)->
                context.client().execute(()->CelestialGpu.receive(payload,context.client().level)));
        ClientPlayNetworking.registerGlobalReceiver(CelestialBoltPayload.TYPE,(payload,context)->
                context.client().execute(()->CelestialGpu.receive(payload,context.client().level)));
        ClientPlayNetworking.registerGlobalReceiver(com.example.orbitalcannon.network.AegisStatePayload.TYPE,(payload,context)->
                context.client().execute(()->CelestialGpu.receive(payload,context.client().level)));
        ClientPlayNetworking.registerGlobalReceiver(com.example.orbitalcannon.network.DivineVisualPayload.TYPE,(payload,context)->
                context.client().execute(()->CelestialGpu.receive(payload,context.client().level)));
        // Verified against the Fabric render API dump. Keep other mods'
        // wrappers intact and never alter the player's F1 preference.
        for(Identifier id:new Identifier[]{VanillaHudElements.CROSSHAIR,VanillaHudElements.HOTBAR,
                VanillaHudElements.ARMOR_BAR,VanillaHudElements.HEALTH_BAR,VanillaHudElements.FOOD_BAR,
                VanillaHudElements.AIR_BAR,VanillaHudElements.MOUNT_HEALTH,VanillaHudElements.INFO_BAR,
                VanillaHudElements.EXPERIENCE_LEVEL,VanillaHudElements.INFO_BAR_FOREGROUND,
                VanillaHudElements.HELD_ITEM_TOOLTIP}){
            HudElementRegistry.replaceElement(id,original->(g,delta)->{
                if(!GpuProbe.suppressVanillaHud())original.extractRenderState(g,delta);
            });
        }
        var category=KeyMapping.Category.register(Identifier.fromNamespaceAndPath("orbitalcannon","studio"));
        var studioKey=KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.orbitalcannon.studio",InputConstants.Type.KEYBOARD,InputConstants.KEY_F8,category));
        var inspectKey=KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.orbitalcannon.inspect",InputConstants.Type.KEYBOARD,InputConstants.KEY_I,category));
        var hudKey=KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.orbitalcannon.relic_hud",InputConstants.Type.KEYBOARD,InputConstants.KEY_F9,category));
        var edenKey=KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.orbitalcannon.eden_wheel",InputConstants.Type.KEYBOARD,InputConstants.KEY_R,category));
        var lensKey=KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.orbitalcannon.eden_lensing",InputConstants.Type.KEYBOARD,InputConstants.KEY_F10,category));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while(lensKey.consumeClick())if(mc.gui.screen()==null&&mc.gui.overlay()==null)RelicPreferences.toggleEdenLensing();
            while(edenKey.consumeClick()){
                if(mc.level!=null&&mc.player!=null&&mc.gui.screen()==null&&mc.gui.overlay()==null
                        &&!mc.player.isUsingItem()&&com.example.orbitalcannon.EdenAppleItem.isApple(mc.player.getMainHandItem())
                        &&!GpuProbe.realStrike()&&!GpuProbe.blackoutVisible())
                    mc.gui.setScreen(new EdenWheel());
            }
            TargetHudState.tick(mc);
            RelicPresentation.tick(mc);
            TargetHudState.updateAim(mc);
            while(inspectKey.consumeClick())RelicPresentation.inspect(mc);
            while(hudKey.consumeClick())if(mc.gui.screen()==null&&mc.gui.overlay()==null)RelicPreferences.toggleHud();
            while(studioKey.consumeClick()){
                if(mc.level!=null && mc.player!=null && mc.gui.screen()==null && mc.gui.overlay()==null)
                    mc.gui.setScreen(new StudioScreen());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(OrbitalBeamPayload.TYPE, (payload, context) ->
                context.client().execute(() -> GpuProbe.receive(payload, context.client().level)));
        ClientPlayNetworking.registerGlobalReceiver(RiftTargetPayload.TYPE,(payload,context)->
                context.client().execute(()->TargetHudState.receive(context.client(),payload)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("orbitalcannon","eden_hud"),(g,delta)->{
            Minecraft mc=Minecraft.getInstance();
            if(mc.player==null||mc.level==null||mc.gui.screen()!=null||mc.gui.overlay()!=null||GpuProbe.realStrike()||GpuProbe.blackoutVisible()||GpuProbe.suppressVanillaHud())return;
            var stack=mc.player.getMainHandItem();
            if(!com.example.orbitalcannon.EdenAppleItem.isApple(stack))return;
            var mode=com.example.orbitalcannon.EdenAppleItem.mode(stack);
            String title="EDEN APPLE / "+mode.label.toUpperCase(Locale.ROOT);
            String hint=mode.control+"  •  R  WHEEL";
            int x=g.guiWidth()/2,y=g.guiHeight()/2+30;
            g.text(mc.font,title,x-mc.font.width(title)/2,y,EdenVisualStyle.color(mode),true);
            g.text(mc.font,hint,x-mc.font.width(hint)/2,y+11,0xFFB8DFFF,true);
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("orbitalcannon","relic_hud"),(g,delta)->{
            Minecraft mc=Minecraft.getInstance();
            if(mc.player==null||mc.level==null||mc.gui.screen()!=null||mc.gui.overlay()!=null
                    ||GpuProbe.holdingRemote(mc)||GpuProbe.realStrike()||GpuProbe.blackoutVisible()||GpuProbe.suppressVanillaHud())return;
            if(!RelicPreferences.hud()||RelicPresentation.inspecting())return;
            int kind=RelicPresentation.held(mc);
            if(kind<0)return;
            int w=g.guiWidth(),h=g.guiHeight(),cx=w/2,cy=h/2;
            if(w<120||h<150)return;
            int event=RelicPresentation.event(kind);
            boolean charge=RelicPresentation.charging(kind),error=event>=2;
            int ink=error?0xEEFF9689:switch(kind){case 0->0xEED7F7FF;case 1->0xEE91E9E1;case 2->0xEEC2A7FF;default->0xEE9CBFFF;};
            String name=switch(kind){case 0->"JUDGEMENT";case 1->"SERAPH HALO";case 2->"CHOIR CANNON";default->"CHERUB ARRAY";};
            String state=switch(event){
                case 0->charge?(kind==0?"EXECUTION CHARGING":"GRAVITY COMPRESSION"):
                        switch(kind){case 0->"IMPACT";case 1->"CONTAINMENT ACTIVE";case 2->"SHOCKWAVE";default->"SENTINELS ACTIVE";};
                case 1->"DISCHARGE COMPLETE";case 2->"CAST INTERRUPTED";case 3->"ARSENAL BUSY";
                case 4->"NO TARGET";case 5->"TARGET UNLOADED";default->kind==0?"LMB  ACTIVATE":"RMB  ACTIVATE";
            };
            int y=Math.min(cy+30,h-74),half=Math.min(58,w/2-8);
            g.text(mc.font,name,cx-mc.font.width(name)/2,y,ink,true);
            g.text(mc.font,state,cx-mc.font.width(state)/2,y+11,error?ink:0xC4D9E4EC,true);
            if(event==0||event==1){
                int active=(int)Math.ceil(12*RelicPresentation.progress(kind));
                for(int i=0;i<12;i++){
                    int x0=cx-half+i*half*2/12,x1=cx-half+(i+1)*half*2/12-1;
                    if(x1>x0)g.fill(x0,y+23,x1,y+25,i<active?ink:0x485D7184);
                }
            }
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("orbitalcannon","target_hud"),(g,delta)->{
            Minecraft mc=Minecraft.getInstance();
            if(mc.player==null||mc.level==null||mc.gui.screen()!=null||mc.gui.overlay()!=null
                    ||!GpuProbe.holdingRemote(mc)||GpuProbe.realStrike()||GpuProbe.blackoutVisible())return;
            BlockPos pos=TargetHudState.displayTarget();
            boolean locked=TargetHudState.target()!=null;
            int event=TargetHudState.feedback();
            // Commit is a brief handoff: the strike itself has no mod HUD.
            if(event==RiftTargetPayload.COMMITTED)return;
            int w=g.guiWidth(),h=g.guiHeight(),cx=w/2,cy=h/2;
            if(w<96||h<100)return;
            boolean error=TargetHudState.error();
            double age=TargetHudState.lockAge();
            int ink=error?0xE8FF776D:locked?0xF2D6FFDF:0xAAB2E9C5;
            int dim=error?0x44FF776D:0x506AEBA1;
            if(locked){
                double scan=Math.min(1.,age/1.15);
                // A travelling light band only, not a permanent green
                // screen filter. Soft edges are approximated in thin strips.
                if(scan<1.){
                    int edge=(int)(scan*h),half=Math.max(6,h/24);
                    for(int j=-half;j<=half;j++){
                        int y=edge+j;if(y<0||y>=h)continue;
                        int a=(int)(48*(1-Math.abs(j)/(double)(half+1))*(1.-.35*scan));
                        if(a>0)g.fill(0,y,w,y+1,(a<<24)|0x33E778);
                    }
                    if(edge>=0&&edge<h)g.fill(0,edge,w,edge+1,0xA65BF69A);
                }
            }
            // Four clean, open corner brackets; leave vanilla aim visible.
            int gap=locked?10+(int)(12*Math.max(0.,1-age/.42)):22;
            int size=locked?8:5;
            for(int sx:new int[]{-1,1})for(int sy:new int[]{-1,1}){
                int x=cx+sx*gap,y=cy+sy*gap;
                g.fill(Math.min(x,x+sx*size),y,Math.max(x,x+sx*size)+1,y+1,ink);
                g.fill(x,Math.min(y,y+sy*size),x+1,Math.max(y,y+sy*size)+1,ink);
            }
            int half=Math.min(90,w/2-10);
            int y=Math.max(14,Math.min(h-78,cy+36));
            String state=switch(event){
                case RiftTargetPayload.NO_TARGET -> "NO TARGET";
                case RiftTargetPayload.UNLOADED -> "SIGNAL LOST";
                case RiftTargetPayload.OUT_OF_RANGE -> "OUT OF RANGE";
                case RiftTargetPayload.BUSY -> "RIFT ACTIVE";
                case RiftTargetPayload.CANCELLED -> "LINK RELEASED";
                case RiftTargetPayload.EXPIRED -> "LINK EXPIRED";
                default -> locked?"TARGET LOCKED":pos==null?"SEARCHING":"RIFT LINK";
            };
            g.text(mc.font,state,cx-mc.font.width(state)/2,y,ink,true);
            if(pos!=null){
                double dx=mc.player.getX()-pos.getX()-.5,dy=mc.player.getY()-pos.getY(),dz=mc.player.getZ()-pos.getZ()-.5;
                double horizontal=Math.hypot(dx,dz),distance=Math.sqrt(dx*dx+dy*dy+dz*dz);
                String data=String.format(Locale.ROOT,"%d  /  %d  /  %d     %.0fm",pos.getX(),pos.getY(),pos.getZ(),distance);
                if(mc.font.width(data)<=w-10)g.text(mc.font,data,cx-mc.font.width(data)/2,y+12,0xBBD4F3E0,true);
                boolean shield=com.example.orbitalcannon.RiftArmor.fullSet(mc.player);
                String warning=shield&&(horizontal<=30||distance<=LockedPreset.GRAVITY_RADIUS)?"RIFT SHIELD ACTIVE":horizontal<=30?"LETHAL COLUMN":distance<=LockedPreset.GRAVITY_RADIUS?"GRAVITY FIELD":"";
                if(!warning.isEmpty())g.text(mc.font,warning,cx-mc.font.width(warning)/2,y+24,shield?0xF2A5F9CE:0xF2FF9A89,true);
            }
            if(locked){
                double remain=Math.min(1.,TargetHudState.remaining()/20.);
                // Thin segmented countdown, no opaque menu panel.
                int width=half*2;
                for(int i=0;i<20;i++){
                    int x0=cx-half+i*width/20,x1=cx-half+(i+1)*width/20-1;
                    if(x1>x0)g.fill(x0,y+37,x1,y+39,i<Math.ceil(remain*20)?ink:dim);
                }
                String hint=String.format(Locale.ROOT,"RMB  FIRE   /   SNEAK  CANCEL   %.1fs",TargetHudState.remaining());
                if(mc.font.width(hint)<=w-8)g.text(mc.font,hint,cx-mc.font.width(hint)/2,y+43,0xBCD0F5DE,true);
            }else if(!error&&event!=RiftTargetPayload.CANCELLED&&event!=RiftTargetPayload.EXPIRED){
                String hint="RMB  LOCK";
                g.text(mc.font,hint,cx-mc.font.width(hint)/2,y+38,0x8AC5E9D4,true);
            }
        });
    }
}
