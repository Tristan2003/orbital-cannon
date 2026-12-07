package com.example.orbitalcannon;

/** Shared deterministic geometry for the celestial abilities. */
final class CelestialPattern {
    static final int CHOIR_CHARGE=36, CHOIR_WAVE=24, CHERUB_LIFE=240, SENTINELS=6;
    static final double CHOIR_RADIUS=18., CHERUB_RANGE=24.;
    record Point(double x,double y,double z){}
    static double clamp(double t){return Math.max(0,Math.min(1,t));}
    static double waveRadius(int age){
        double t=clamp((age-CHOIR_CHARGE+1.)/CHOIR_WAVE);
        return CHOIR_RADIUS*t;
    }
    static Point choirNode(int age,int index){
        double t=clamp(age/(double)CHOIR_CHARGE),r=5.5*(1-t*t)+.3;
        double a=index*Math.PI/3+age*.13+age*age*.0018;
        return new Point(Math.cos(a)*r,1.4+Math.sin(t*Math.PI)*2+.32*Math.sin(a*2)*(1-t),Math.sin(a)*r);
    }
    static Point cherubNode(int age,int index){
        double a=index*Math.PI/3+age*.10;
        double r=2.4+.2*Math.sin(age*.07+index);
        return new Point(Math.cos(a)*r,2.1+.35*Math.sin(a*2),Math.sin(a)*r);
    }
    private CelestialPattern(){}
}
