package com.example.orbitalcannon;
/** Pure combat constants and cone test, independent of rendering. */
public final class DivineBalance {
    public static final int BLADE_DAMAGE=24,BOW_DAMAGE=32,SCYTHE_DAMAGE=28;
    public static final double BLADE_RANGE=5,BOW_RANGE=64,BOW_SPEED=4,SCYTHE_RANGE=8,SCYTHE_DOT=.573576436;
    public static final int SHIELD_TICKS=60,SHIELD_HP=40,MAX_BOLTS=24;
    public static final double SHIELD_DOT=.5;
    private DivineBalance(){}
    public static double bowPower(int ticks){double t=Math.max(0,Math.min(20,ticks))/20.;return (t*t+2*t)/3.;}
    public static boolean inCone(double dot,double distance,double range,double minimumDot){
        return Double.isFinite(dot)&&Double.isFinite(distance)&&distance>=0&&distance<=range&&dot>=minimumDot;
    }
}
