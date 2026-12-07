package com.example.orbitalcannon.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Read-only Studio summary; settings are compiled into the release. */
final class StudioScreen extends Screen {
    private static final String[] LABELS={"Main orb radius","Main orb burial","Secondary orb radius","Secondary orb burial","Secondary orb distance","Maximum orbital speed","Rim brightness","Cinematic duration","Cooldown","Lensing strength","Lensing radius","Secondary lensing","Collapse refraction","Gravity strength","Gravity radius"};
    private static final String[] UNITS={" blocks","%"," blocks","%"," blocks","x","%"," s"," s","%","x","%","%","%"," blocks"};
    private final double[] locked=values(StudioPreset.current());
    private int left,top,panelWidth,columns,rows;
    StudioScreen(){super(Component.literal("Event Horizon Studio — Locked"));}
    private static double[] values(StudioPreset p){
        return new double[]{p.mainOrbRadius(),p.burialPercent(),p.secondaryOrbRadius(),p.secondaryBurialPercent(),p.secondaryOrbDistance(),
                p.maximumOrbitalSpeed(),p.rimBrightness(),p.blackoutDuration(),p.cooldownSeconds(),p.lensingStrength(),p.lensingRadiusMultiplier(),p.secondaryLensingStrength(),p.collapseRefractionStrength(),p.gravityStrength(),p.gravityRadius()};
    }
    @Override protected void init(){
        panelWidth=Math.min(480,width-16);
        left=(width-panelWidth)/2;
        columns=panelWidth>=280?2:1;
        if(height<220&&panelWidth>=340)columns=3;
        rows=(LABELS.length+columns-1)/columns;
        top=Math.max(4,(height-70-rows*16)/2);
        addRenderableWidget(Button.builder(Component.literal("Done"),b->onClose())
            .bounds(width/2-50,Math.min(height-24,top+48+rows*16),100,20).build());
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xA8000000);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        super.extractRenderState(g,mx,my,delta);
        g.centeredText(font,title,width/2,top+3,0xFFE3F5FF);
        g.centeredText(font,Component.literal("Fixed release preset — settings cannot be edited"),width/2,top+16,0xFFBCCDD6);
        int widgetWidth=panelWidth/columns;
        for(int i=0;i<LABELS.length;i++){
            double n=locked[i];
            String number=n==Math.rint(n)?Long.toString(Math.round(n)):String.format(java.util.Locale.ROOT,"%.1f",n);
            String label=LABELS[i]+": "+number+UNITS[i];
            g.centeredText(font,Component.literal(label),left+(i%columns)*widgetWidth+widgetWidth/2,top+30+(i/columns)*16,0xFFE3F5FF);
        }
        g.centeredText(font,Component.literal("Destroy bedrock: "+(StudioPreset.current().destroyBedrock()?"ON":"OFF")),width/2,top+32+rows*16,0xFFBCCDD6);
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(null);}
}
