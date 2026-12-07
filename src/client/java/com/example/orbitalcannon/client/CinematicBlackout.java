package com.example.orbitalcannon.client;

import com.example.orbitalcannon.StrikeTimeline;

/** Full-screen fade. The rift itself is rendered at its real world coordinates. */
final class CinematicBlackout {
    @FunctionalInterface interface Sink {void vertex(float x,float y,float z,float alpha);}
    private CinematicBlackout(){}
    static final int FADE_IN_TICKS=48;
    static final int HOLD_AFTER_IMPACT_TICKS=400;
    static final int RECOVERY_TICKS=160;
    static final int RETIRE_AFTER_IMPACT_TICKS=HOLD_AFTER_IMPACT_TICKS+RECOVERY_TICKS+2;
    static double retireAfterImpact(double charge){return StudioPreset.current().holdTicks(StrikeTimeline.formation(charge))+RECOVERY_TICKS+2;}
    static double opacity(double age,double charge){
        return smooth(age/FADE_IN_TICKS)*(1-smooth((age-charge-StudioPreset.current().holdTicks(StrikeTimeline.formation(charge)))/RECOVERY_TICKS));
    }
    static double smooth(double x){x=Math.max(0,Math.min(1,x));return x*x*x*(x*(x*6-15)+10);}
    static void mesh(Sink v,float a){
        v.vertex(-1,-1,.5f,a); v.vertex(1,-1,.5f,a);
        v.vertex(1,1,.5f,a); v.vertex(-1,1,.5f,a);
    }
}
