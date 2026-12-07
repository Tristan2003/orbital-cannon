package com.example.orbitalcannon.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.fabricmc.loader.api.FabricLoader;

/** Client-only editor; no server packet is sent. */
final class StudioScreen extends Screen {
    private static final String[] LABELS={"Main orb radius","Main orb burial","Secondary orb radius","Secondary orb burial","Secondary orb distance","Maximum orbital speed","Rim brightness","Cinematic duration","Cooldown","Lensing strength","Lensing radius","Secondary lensing","Collapse refraction","Gravity strength","Gravity radius"};
    private static final String[] UNITS={" blocks","%"," blocks","%"," blocks","x","%"," s"," s","%","x","%","%","%"," blocks"};
    private static final double[] MIN={5,0,1,0,0,1,0,20,0,0,1.2,0,0,0,30}, MAX={65,90,8,90,100,15,100,60,120,100,4,100,100,100,200};
    private final double[] draft;
    private boolean destroyBedrock;
    private Button bedrockToggle;
    private final SettingSlider[] sliders=new SettingSlider[LABELS.length];
    private String status="Main radius = excavation radius; next strike.";
    private boolean error;
    private int left,top,panelWidth;
    StudioScreen(){
        super(Component.literal("Event Horizon Studio"));
        var preset=StudioPreset.current();
        draft=values(preset);
        destroyBedrock=preset.destroyBedrock();
    }
    private static double[] values(StudioPreset p){
        return new double[]{p.mainOrbRadius(),p.burialPercent(),p.secondaryOrbRadius(),p.secondaryBurialPercent(),p.secondaryOrbDistance(),
                p.maximumOrbitalSpeed(),p.rimBrightness(),p.blackoutDuration(),p.cooldownSeconds(),p.lensingStrength(),p.lensingRadiusMultiplier(),p.secondaryLensingStrength(),p.collapseRefractionStrength(),p.gravityStrength(),p.gravityRadius()};
    }
    private StudioPreset preset(){return new StudioPreset(draft[0],draft[1],draft[2],draft[5],draft[6],draft[7],draft[3],draft[4],draft[8],destroyBedrock,draft[9],draft[10],draft[11],draft[12],draft[13],draft[14]);}
    @Override protected void init(){
        panelWidth=Math.min(480,width-16);
        left=(width-panelWidth)/2;
        int columns=height<460?2:1;
        if(height<282&&panelWidth>=340)columns=3;
        int rows=(LABELS.length+columns-1)/columns;
        int widgetWidth=(panelWidth-24-(columns-1)*8)/columns;
        top=Math.max(4,(height-84-rows*24)/2);
        for(int i=0;i<LABELS.length;i++){
            int x=left+12+(i%columns)*(widgetWidth+8);
            int y=top+25+(i/columns)*24;
            sliders[i]=addRenderableWidget(new SettingSlider(x,y,widgetWidth,i));
        }
        int toggleY=top+25+rows*24;
        bedrockToggle=addRenderableWidget(Button.builder(bedrockLabel(),b -> {
            destroyBedrock=!destroyBedrock;
            b.setMessage(bedrockLabel());
            status=destroyBedrock?"Warning: BREACH opens the world floor.":"Bedrock protected; next strike.";
            error=destroyBedrock;
        }).bounds(left+12,toggleY,panelWidth-24,20).build());
        int buttonY=toggleY+26;
        int bw=(panelWidth-32)/3;
        addRenderableWidget(Button.builder(Component.literal("Reset"),b -> {
            System.arraycopy(values(StudioPreset.DEFAULT),0,draft,0,draft.length);
            for(SettingSlider slider:sliders)slider.sync();
            destroyBedrock=StudioPreset.DEFAULT.destroyBedrock();
            bedrockToggle.setMessage(bedrockLabel());
            status="Defaults restored. Apply to save.";error=false;
        }).bounds(left+8,buttonY,bw,20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"),b -> onClose())
                .bounds(left+12+bw,buttonY,bw,20).build());
        addRenderableWidget(Button.builder(Component.literal("Apply & return"),b -> apply())
                .bounds(left+16+bw*2,buttonY,bw,20).build());
    }
    private Component bedrockLabel(){return Component.literal("Destroy bedrock: "+(destroyBedrock?"ON":"OFF"));}
    private void apply(){
        try{
            StudioPreset.save(FabricLoader.getInstance().getConfigDir(),preset());
            onClose();
        }catch(Exception e){status="Save failed: "+e.getClass().getSimpleName();error=true;}
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xA8000000);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        super.extractRenderState(g,mx,my,delta);
        g.centeredText(font,title,width/2,top+3,0xFFE3F5FF);
        g.centeredText(font,Component.literal(status),width/2,top+14,error?0xFFFF7777:0xFFBCCDD6);
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(null);}
    private final class SettingSlider extends AbstractSliderButton {
        private final int index;
        SettingSlider(int x,int y,int w,int i){
            super(x,y,w,20,Component.empty(),(draft[i]-MIN[i])/(MAX[i]-MIN[i]));
            index=i;updateMessage();
        }
        void sync(){value=(draft[index]-MIN[index])/(MAX[index]-MIN[index]);updateMessage();}
        @Override protected void updateMessage(){
            double n=Math.round((MIN[index]+value*(MAX[index]-MIN[index]))*10)/10.0;
            String number=n==Math.rint(n)?Long.toString(Math.round(n)):String.format(java.util.Locale.ROOT,"%.1f",n);
            setMessage(Component.literal(LABELS[index]+": "+number+UNITS[index]));
        }
        @Override protected void applyValue(){
            double n=MIN[index]+value*(MAX[index]-MIN[index]);
            draft[index]=Math.round(n*10)/10.0;
        }
    }
}
