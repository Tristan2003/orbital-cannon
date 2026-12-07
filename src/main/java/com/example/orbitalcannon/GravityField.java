package com.example.orbitalcannon;

import java.nio.file.Path;

/** Pure server-side velocity steering; no teleporting or permanent entity flags. */
final class GravityField {
    record Settings(double strength,double radius){}
    record Force(double x,double y,double z){}
    static final Settings DEFAULT=new Settings(LockedPreset.GRAVITY_STRENGTH,LockedPreset.GRAVITY_RADIUS);
    static final Force ZERO=new Force(0,0,0);
    static Settings read(Path config){return DEFAULT;}
    private static double clamp(double n,double lo,double hi){return Math.max(lo,Math.min(hi,n));}
    private static double smooth(double n){n=clamp(n,0,1);return n*n*(3-2*n);}
    static Force force(Settings settings,int age,double dx,double dy,double dz,double vx,double vy,double vz,double mainRadius){
        if(settings.strength<=0||age<40||age>=StrikeTimeline.FORMATION)return ZERO;
        double distance=Math.sqrt(dx*dx+dy*dy+dz*dz);
        if(!Double.isFinite(distance)||distance>=settings.radius)return ZERO;
        double horizontal=Math.hypot(dx,dz);
        double ux=horizontal>1e-6?dx/horizontal:0,uz=horizontal>1e-6?dz/horizontal:0;
        double phase=smooth((age-40)/120.);
        double collapse=smooth((age-206)/34.);
        double falloff=1-smooth((distance-settings.radius*.20)/(settings.radius*.80));
        double power=settings.strength/100.*phase*falloff;
        if(power<1e-6)return ZERO;
        // Positive target-relative offset is away from the singularity.
        // Steer toward a bounded inward velocity plus a tangential component.
        double inward=(.38+1.30*collapse)*smooth(horizontal/Math.max(2,mainRadius*.22));
        double tangential=(.48+.48*phase)*(1-collapse)*smooth(horizontal/Math.max(2,mainRadius*.5));
        double targetX=(-ux*inward-uz*tangential)*power;
        double targetZ=(-uz*inward+ux*tangential)*power;
        double targetY=clamp((Math.min(12,mainRadius*.35)-dy)*.065,-.55,.55)*power;
        double blend=.12+.16*collapse;
        double ax=clamp((targetX-vx)*blend,-.22,.22)*phase*falloff;
        double az=clamp((targetZ-vz)*blend,-.22,.22)*phase*falloff;
        double ay=clamp((targetY-vy)*blend,-.18,.18)*phase*falloff;
        // Strength must also scale damping; near zero is effectively off.
        double strength=settings.strength/100.;
        return new Force(ax*strength,ay*strength,az*strength);
    }
    private GravityField(){}
}
