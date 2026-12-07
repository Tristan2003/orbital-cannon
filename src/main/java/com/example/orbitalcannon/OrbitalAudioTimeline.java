package com.example.orbitalcannon;

/** Shared nominal 20-TPS audio timings; mirror SecondaryOrbSequence visual schedule. */
final class OrbitalAudioTimeline {
    static final int ORBS=6;
    static final int[] PULSES={184,195,204,212,218,223};
    static int arrival(int i){return 80+i*20;}
    static double landingAngle(int i,int charge,double maxSpeed){
        double elapsed=arrival(i)-80.;
        double span=Math.max(1,charge*.98-80.);
        double q=Math.min(elapsed,span);
        return i*Math.PI/3+.035*(q+(maxSpeed-1)*q*q*q/(3*span*span)+maxSpeed*Math.max(0,elapsed-span));
    }
    private OrbitalAudioTimeline(){}
}
