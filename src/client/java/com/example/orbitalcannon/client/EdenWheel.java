package com.example.orbitalcannon.client;
import com.example.orbitalcannon.EdenAppleItem;
import com.example.orbitalcannon.EdenMode;
import com.example.orbitalcannon.network.EdenModePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Non-pausing radial selection screen. Click a sector; Escape cancels. */
final class EdenWheel extends Screen {
    private int cx,cy,radius,selected;
    private java.util.List<EdenWheelLayout.Span> spans=java.util.List.of();
    EdenWheel(){super(Component.literal("EDEN APPLE"));}
    @Override protected void init(){
        cx=width/2;cy=height/2;
        radius=Math.max(42,Math.min(103,Math.min(width/2-54,height/2-30)));
        spans=EdenWheelLayout.spans(Math.max(20,radius-26),radius+13);
        if(minecraft.player!=null)selected=EdenAppleItem.mode(minecraft.player.getMainHandItem()).ordinal();
        for(EdenMode mode:EdenMode.values()){
            double angle=mode.ordinal()*Math.PI/4-Math.PI/2;
            int x=cx+(int)Math.round(Math.cos(angle)*radius),y=cy+(int)Math.round(Math.sin(angle)*radius);
            int bw=Math.max(44,Math.min(78,radius-8));
            addRenderableWidget(Button.builder(Component.literal(mode.label),b->choose(mode)).bounds(x-bw/2,y-10,bw,20).build());
        }
    }
    private void choose(EdenMode mode){
        if(minecraft.player!=null&&EdenAppleItem.isApple(minecraft.player.getMainHandItem())&&!minecraft.player.isUsingItem()&&ClientPlayNetworking.canSend(EdenModePayload.TYPE))
            ClientPlayNetworking.send(new EdenModePayload(mode.ordinal()));
        onClose();
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta){g.fill(0,0,width,height,0xB0000000);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        // Cached horizontal spans: no trig or pixel-sized quads in the frame loop.
        int hover=EdenWheelLayout.sector(mx-cx,my-cy,Math.max(18,radius-35));
        if(Math.hypot(mx-cx,my-cy)>radius+40)hover=-1;
        int preview=hover<0?selected:hover;
        for(var span:spans){
            int k=span.sector();
            int ink=EdenVisualStyle.color(EdenMode.fromId(k));
            int color=k==preview?(0xC0000000|(ink&0x00FFFFFF)):k==selected?0xB45A347A:0xA422182E;
            g.fill(cx+span.x0(),cy+span.y(),cx+span.x1(),cy+span.y()+1,color);
        }
        for(int y=-19;y<=19;y++){
            int span=(int)Math.sqrt(361-y*y);
            g.fill(cx-span,cy+y,cx+span+1,cy+y+1,0xFF07040D);
        }
        super.extractRenderState(g,mx,my,delta);
        g.centeredText(font,title,cx,cy-11,0xFFE6CCFF);
        var mode=EdenMode.fromId(preview);
        g.centeredText(font,Component.literal(mode.label),cx,cy+2,EdenVisualStyle.color(mode));
        g.centeredText(font,Component.literal(mode.control+" • "+mode.description),cx,Math.max(3,cy-radius-28),EdenVisualStyle.color(mode));
        g.centeredText(font,Component.literal("Select ability  •  Esc cancel"),cx,Math.min(height-12,cy+radius+18),0xFFB6A5CD);
    }
    @Override public void tick(){if(minecraft.player==null||!EdenAppleItem.isApple(minecraft.player.getMainHandItem())||!minecraft.player.isAlive())onClose();}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(null);}
}
