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
    EdenWheel(){super(Component.literal("EDEN APPLE"));}
    @Override protected void init(){
        cx=width/2;cy=height/2;
        radius=Math.max(42,Math.min(103,Math.min(width/2-54,height/2-30)));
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
        // Raster annulus, eight distinct sectors and a solid event horizon.
        int outer=radius+13,inner=Math.max(20,radius-26);
        for(int y=-outer;y<=outer;y++)for(int x=-outer;x<=outer;x++){
            int rr=x*x+y*y;
            if(rr>outer*outer||rr<inner*inner)continue;
            double ang=Math.atan2(y,x)+Math.PI/2;
            int k=Math.floorMod((int)Math.round(ang/(Math.PI/4)),8);
            double local=ang-k*Math.PI/4;
            if(Math.abs(Math.sin(local*4))>.96)continue;
            g.fill(cx+x,cy+y,cx+x+1,cy+y+1,k==selected?0xD363329B:0xA422182E);
        }
        for(int y=-19;y<=19;y++){
            int span=(int)Math.sqrt(361-y*y);
            g.fill(cx-span,cy+y,cx+span+1,cy+y+1,0xFF07040D);
        }
        super.extractRenderState(g,mx,my,delta);
        g.centeredText(font,title,cx,cy-11,0xFFE6CCFF);
        g.centeredText(font,Component.literal(EdenMode.fromId(selected).label),cx,cy+2,0xFFB8DFFF);
        g.centeredText(font,Component.literal("Select ability  •  Esc cancel"),cx,Math.min(height-12,cy+radius+18),0xFFB6A5CD);
    }
    @Override public void tick(){if(minecraft.player==null||!EdenAppleItem.isApple(minecraft.player.getMainHandItem())||!minecraft.player.isAlive())onClose();}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(null);}
}
