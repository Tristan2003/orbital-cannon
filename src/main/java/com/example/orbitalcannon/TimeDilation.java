package com.example.orbitalcannon;

/** Local motion slowdown, not a change to tick scheduling or entity age. */
final class TimeDilation {
    static final int START=140, PEAK=232;
    static final double INNER_RADIUS=40., MIN_RATE=.15;
    private static double smooth(double x){
        x=Math.max(0.,Math.min(1.,x));return x*x*(3.-2.*x);
    }
    static double rate(int age,double distance,double radius){
        if(age<=START||age>=StrikeTimeline.IMPACT||!Double.isFinite(distance)
                ||!Double.isFinite(radius)||radius<=0||distance>=radius)return 1.;
        double inner=Math.min(INNER_RADIUS,radius*.5);
        double range=1.-smooth((distance-inner)/(radius-inner));
        double time=smooth((age-START)/(double)(PEAK-START));
        return 1.-(1.-MIN_RATE)*time*range;
    }
    private TimeDilation(){}
}
