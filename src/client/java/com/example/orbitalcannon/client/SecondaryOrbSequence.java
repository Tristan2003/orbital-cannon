package com.example.orbitalcannon.client;

/** Nominal 20-TPS timeline; mirrored by the analytic scene shader. */
final class SecondaryOrbSequence {
    static final int COUNT=6,FIRST_ARRIVAL=80,INTERVAL=20,DESCENT=8,FADE_END=8;
    static double arrival(int index){return FIRST_ARRIVAL+index*INTERVAL;}
    static double spin(double age,double charge,double maxSpeed){
        double elapsed=Math.max(0,age-FIRST_ARRIVAL);
        double span=Math.max(1,charge*.98-FIRST_ARRIVAL);
        double q=Math.min(elapsed,span);
        return .035*(q+(maxSpeed-1)*q*q*q/(3*span*span)+maxSpeed*Math.max(0,elapsed-span));
    }
    private SecondaryOrbSequence(){}
}
