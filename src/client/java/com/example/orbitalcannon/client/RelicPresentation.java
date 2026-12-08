package com.example.orbitalcannon.client;
import com.example.orbitalcannon.OrbitalCannonMod;
import com.example.orbitalcannon.RelicTimeline;
import com.example.orbitalcannon.network.RelicStatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.item.ItemStack;
/** Latest accepted cast per kind, scoped to the local world and player. */
public final class RelicPresentation {
    private record State(int id,int age,int event,long time){}
    private static final State[] states=new State[4],errors=new State[4];
    private static ClientLevel world;
    private static Object player;
    private RelicPresentation(){}
    public static void tick(Minecraft mc){
        if(world!=mc.level||player!=mc.player||mc.player==null||!mc.player.isAlive()){
            java.util.Arrays.fill(states,null);java.util.Arrays.fill(errors,null);
            world=mc.level;player=mc.player;
        }
    }
    static void receive(Minecraft mc,RelicStatePayload p){
        tick(mc);
        if(mc.player==null||!mc.player.isAlive()||mc.level==null)return;
        int k=p.kind();
        if(k<0||k>=4||p.duration()!=RelicTimeline.duration(k)||p.age()<0||p.age()>p.duration()||p.event()<0||p.event()>5)return;
        long now=System.nanoTime();
        if(p.event()>=RelicStatePayload.BUSY){errors[k]=new State(0,0,p.event(),now);return;}
        State old=states[k];
        if(old!=null&&(p.castId()<old.id()||p.castId()==old.id()&&(p.age()<old.age()||old.event()!=RelicStatePayload.ACTIVE)))return;
        states[k]=new State(p.castId(),p.age(),p.event(),now);
        if(p.event()==RelicStatePayload.ACTIVE)errors[k]=null;
    }
    private static double elapsed(State s){return Math.max(0,(System.nanoTime()-s.time())/50_000_000.);}
    private static State current(int k){
        if(k<0||k>=4)return null;
        State s=states[k];
        if(s==null)return null;
        return elapsed(s)<=(s.event()==0?24:s.event()==1?12:18)?s:null;
    }
    public static int frame(ItemStack stack,ClientLevel level,int kind){
        Minecraft mc=Minecraft.getInstance();
        if(level==null||level!=world||level!=mc.level||mc.player==null||player!=mc.player||!mc.player.isAlive())return -1;
        if(stack!=mc.player.getMainHandItem()&&stack!=mc.player.getOffhandItem())return -1;
        State s=current(kind);
        if(s==null||s.event()==RelicStatePayload.CANCELLED)return -1;
        return RelicTimeline.pose(kind,s.age(),elapsed(s),s.event()==RelicStatePayload.FINISHED);
    }
    static int held(Minecraft mc){
        if(mc.player==null)return -1;
        int main=OrbitalCannonMod.livingRelicKind(mc.player.getMainHandItem().getItem());
        return main>=0?main:OrbitalCannonMod.livingRelicKind(mc.player.getOffhandItem().getItem());
    }
    static int event(int k){
        State error=errors[k];
        if(error!=null&&elapsed(error)<30)return error.event();
        State s=current(k);
        return s==null?-1:s.event();
    }
    static boolean charging(int k){State s=current(k);return s!=null&&s.event()==0&&RelicTimeline.charging(k,s.age());}
    static double progress(int k){
        State s=current(k);
        return s==null?0:s.event()==1?1:RelicTimeline.progress(k,s.age(),elapsed(s));
    }
}
