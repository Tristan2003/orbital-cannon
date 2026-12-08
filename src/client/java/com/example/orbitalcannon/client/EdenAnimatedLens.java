package com.example.orbitalcannon.client;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.entity.HumanoidArm;
import com.example.orbitalcannon.EdenAppleItem;
/** Last rendered main-hand root sample. World refraction precedes the hand pass,
 * so only recent, same-world samples may influence the approximate optical pose. */
final class EdenAnimatedLens {
    record Sample(Object world,Object player,int mode,float bob,float scale,long time){}
    private static Sample latest;
    static void capture(ItemDisplayContext context,float bob,float scale){
        var mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null||!mc.options.getCameraType().isFirstPerson()||!EdenAppleItem.isApple(mc.player.getMainHandItem()))return;
        boolean left=mc.player.getMainArm()==HumanoidArm.LEFT;
        if(context!=(left?ItemDisplayContext.FIRST_PERSON_LEFT_HAND:ItemDisplayContext.FIRST_PERSON_RIGHT_HAND))return;
        if(!Float.isFinite(bob)||!Float.isFinite(scale))return;
        latest=new Sample(mc.level,mc.player,EdenAppleItem.mode(mc.player.getMainHandItem()).ordinal(),Math.clamp(bob,-.16f,.16f),Math.clamp(scale,.45f,1.4f),System.nanoTime());
    }
    static Sample current(Minecraft mc,int mode){
        var s=latest;
        return s!=null&&s.world()==mc.level&&s.player()==mc.player&&s.mode()==mode&&System.nanoTime()-s.time()<150_000_000L?s:null;
    }
    private EdenAnimatedLens(){}
}
