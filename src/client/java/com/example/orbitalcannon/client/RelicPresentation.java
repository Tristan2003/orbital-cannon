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
    private static final long[] recoilAt=new long[4];
    private static ItemStack inspected;
    private static long inspectAt;
    private RelicPresentation(){}
    public static void tick(Minecraft mc){
        if(world!=mc.level||player!=mc.player||mc.player==null||!mc.player.isAlive()){
            java.util.Arrays.fill(states,null);java.util.Arrays.fill(errors,null);java.util.Arrays.fill(recoilAt,0);
            inspected=null;inspectAt=0;
            world=mc.level;player=mc.player;
        }
        if(inspected!=null&&(mc.player==null||mc.gui.screen()!=null||mc.gui.overlay()!=null||!heldStack(mc,inspected)||GpuProbe.realStrike()||GpuProbe.blackoutVisible()||System.nanoTime()-inspectAt>=1_600_000_000L))inspected=null;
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
        if(old==null||p.castId()!=old.id())recoilAt[k]=0;
        if(k==0&&p.event()==RelicStatePayload.FINISHED||k==2&&p.event()==RelicStatePayload.ACTIVE&&p.age()>=36&&(old==null||old.id()!=p.castId()||old.age()<36))
            recoilAt[k]=now;
        if(p.event()==RelicStatePayload.ACTIVE)inspected=null;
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
        if(s==null)return -1;
        if(s.event()==RelicStatePayload.FINISHED||s.event()==RelicStatePayload.CANCELLED){
            int start=s.event()==RelicStatePayload.FINISHED?23:RelicTimeline.pose(kind,s.age(),0,false);
            return RelicTimeline.retract(start,elapsed(s));
        }
        return RelicTimeline.pose(kind,s.age(),elapsed(s),false);
    }
    private static boolean heldStack(Minecraft mc,ItemStack stack){
        return mc.player!=null&&(stack==mc.player.getMainHandItem()||stack==mc.player.getOffhandItem());
    }
    private static boolean eligible(ItemStack stack){
        return OrbitalCannonMod.livingRelicKind(stack.getItem())>=0||OrbitalCannonMod.ORBITAL_REMOTE!=null&&stack.is(OrbitalCannonMod.ORBITAL_REMOTE);
    }
    static void inspect(Minecraft mc){
        if(mc.player==null||mc.level==null||mc.gui.screen()!=null||mc.gui.overlay()!=null||GpuProbe.realStrike()||GpuProbe.blackoutVisible())return;
        ItemStack stack=mc.player.getMainHandItem();
        if(!eligible(stack))stack=mc.player.getOffhandItem();
        if(!eligible(stack))return;
        int k=OrbitalCannonMod.livingRelicKind(stack.getItem());
        State s=current(k);
        if(s!=null&&s.event()==RelicStatePayload.ACTIVE)return;
        if(k<0&&TargetHudState.target()!=null)return;
        inspected=stack;inspectAt=System.nanoTime();
    }
    public static int handPose(ItemStack stack,ClientLevel level,int kind){
        Minecraft mc=Minecraft.getInstance();
        if(level==null||level!=world||player!=mc.player||mc.player==null||!mc.player.isAlive()||!heldStack(mc,stack))return 0;
        if(mc.gui.screen()!=null||mc.gui.overlay()!=null||GpuProbe.realStrike()||GpuProbe.blackoutVisible())return 0;
        if(kind>=0&&kind<4&&RelicPreferences.recoil()&&recoilAt[kind]!=0){
            int pose=RelicTimeline.recoil((System.nanoTime()-recoilAt[kind])/50_000_000.);
            if(pose!=0)return pose;
        }
        if(inspected==stack)return RelicTimeline.inspection((System.nanoTime()-inspectAt)/50_000_000.);
        return 0;
    }
    static boolean inspecting(){return inspected!=null;}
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
