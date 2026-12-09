package com.example.orbitalcannon;

/** Central combat/visual balance for celestial relics. Damage is in health points (2 per heart). */
public final class CelestialBalance {
    public static final int JUDGEMENT_RADIUS=6, JUDGEMENT_MAX_DAMAGE=48, JUDGEMENT_EDGE_DAMAGE=20;
    public static final int HALO_DAMAGE=8, HALO_PULSE_INTERVAL=20;
    public static final int CHOIR_DAMAGE=36, CHERUB_BOLT_DAMAGE=12, CHERUB_FINAL_DAMAGE=36;
    public static final double CHOIR_PUSH=2.8, CHOIR_LIFT=.95, HALO_DEFLECTION=1.8;
    private CelestialBalance(){}
    private static double falloff(double distance){return 1.-Math.max(0.,Math.min(1.,distance/JUDGEMENT_RADIUS));}
    public static int blastDamage(double distance){
        if(!Double.isFinite(distance)||distance>JUDGEMENT_RADIUS)return 0;
        return (int)Math.round(JUDGEMENT_EDGE_DAMAGE+(JUDGEMENT_MAX_DAMAGE-JUDGEMENT_EDGE_DAMAGE)*falloff(distance));
    }
    public static double blastPush(double distance){
        return 1.15+1.50*falloff(distance);
    }
    public static double blastLift(double distance){
        return .45+.55*falloff(distance);
    }
    /** Visual shell expands to the exact gameplay radius, then fades. */
    public static double blastRadius(double after){
        return Math.max(.15,JUDGEMENT_RADIUS*Math.max(0.,Math.min(1.,after/9.)));
    }
}
