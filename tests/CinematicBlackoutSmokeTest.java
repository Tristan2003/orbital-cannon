package com.example.orbitalcannon.client;
/** Verify the entire extended timeline and the lifetime of the late world composite. */
public final class CinematicBlackoutSmokeTest {
    public static void main(String[] args){
        int frames=0;
        for(double charge:new double[]{120,240,360}){
            double end=charge+CinematicBlackout.HOLD_AFTER_IMPACT_TICKS+CinematicBlackout.RECOVERY_TICKS;
            double prior=0;
            for(double t=0;t<=charge+CinematicBlackout.RETIRE_AFTER_IMPACT_TICKS;t+=.25){
                double a=CinematicBlackout.opacity(t,charge);
                if(!Double.isFinite(a)||a<0||a>1)throw new AssertionError("invalid opacity "+a);
                if(t>=CinematicBlackout.FADE_IN_TICKS&&t<=charge+CinematicBlackout.HOLD_AFTER_IMPACT_TICKS&&a!=1)throw new AssertionError("not black at "+t);
                if((t==0||t>=end)&&a!=0)throw new AssertionError("not restored at "+t);
                if(t>0 && t<CinematicBlackout.FADE_IN_TICKS && a<prior)throw new AssertionError("nonmonotonic fade-in");
                if(t>=charge+CinematicBlackout.HOLD_AFTER_IMPACT_TICKS && a>prior)throw new AssertionError("nonmonotonic recovery");
                if(Math.abs(a-prior)>.011)throw new AssertionError("abrupt transition at "+t);
                int[] n={0}; int[] corners={0};
                CinematicBlackout.mesh((x,y,z,alpha)->{
                    if(Math.abs(x)!=1||Math.abs(y)!=1||z!=.5f||alpha!=(float)a)throw new AssertionError();
                    corners[0]|=1<<((x>0?1:0)+(y>0?1:0)*2);n[0]++;
                },(float)a);
                if(n[0]!=4||corners[0]!=15)throw new AssertionError("quad must cover all corners");
                prior=a;frames++;
            }
            if(CinematicBlackout.opacity(charge+CinematicBlackout.RETIRE_AFTER_IMPACT_TICKS,charge)!=0)throw new AssertionError("retired before restoration");
        }
        System.out.println("PASS "+frames+" fade frames, monotonic recovery, retirement after zero opacity and full-screen quad coverage");
    }
}
