package com.example.orbitalcannon;

import java.nio.file.Path;

/** Bounded orbital velocity steering. Coordinates are relative to the strike. */
final class GravityField {
    record Settings(double strength,double radius){}
    record Force(double x,double y,double z){}
    record Orb(double x,double y,double z,double radius){}
    record Frame(int age,double mainRadius,double phase,double collapse,Orb[] secondaries){}
    static final Settings DEFAULT=new Settings(LockedPreset.GRAVITY_STRENGTH,LockedPreset.GRAVITY_RADIUS);
    static final Force ZERO=new Force(0,0,0);
    static final double MAX_HORIZONTAL=3.2,MAX_VERTICAL=1.65;
    static final double MAX_ACCEL_XZ=.72,MAX_ACCEL_Y=.65;
    static Settings read(Path config){return DEFAULT;}
    private static double clamp(double n,double lo,double hi){return Math.max(lo,Math.min(hi,n));}
    private static double smooth(double n){n=clamp(n,0,1);return n*n*(3-2*n);}
    private static double mix(double a,double b,double t){return a+(b-a)*t;}

    /** Mirror fragmentSphere/orbSpin in the cinematic shader once per tick. */
    static Frame frame(int age,double mainRadius){
        double charge=StrikeTimeline.FORMATION;
        double p=age/charge;
        double collapse=smooth((p-.86)/.12);
        double elapsed=Math.max(0,age-80.);
        double span=Math.max(1,charge*.98-80.);
        double q=Math.min(elapsed,span),speed=LockedPreset.ORBIT_SPEED;
        double spin=.035*(q+(speed-1)*q*q*q/(3*span*span)+speed*Math.max(0,elapsed-span));
        double radial=(mainRadius+LockedPreset.SECONDARY_RADIUS+LockedPreset.SECONDARY_DISTANCE)*(1-collapse);
        Orb[] orbs=new Orb[6];
        for(int i=0;i<6;i++){
            double growth=smooth((age-(80+i*20))/4.);
            if(growth<.25)continue;
            double r=Math.max(.01,LockedPreset.SECONDARY_RADIUS*growth*(1-.25*collapse));
            double theta=i*Math.PI/3+spin;
            orbs[i]=new Orb(Math.cos(theta)*radial,r*(1-2*LockedPreset.SECONDARY_BURIAL/100),Math.sin(theta)*radial,r);
        }
        return new Frame(age,mainRadius,smooth((age-40)/35.),collapse,orbs);
    }

    static Force force(Settings settings,Frame f,int lane,double dx,double dy,double dz,
                       double vx,double vy,double vz,double surfaceY,double damping){
        if(settings.strength<=0||f.age<40||f.age>=StrikeTimeline.FORMATION)return ZERO;
        double distance=Math.sqrt(dx*dx+dy*dy+dz*dz);
        if(!Double.isFinite(distance)||distance>=settings.radius||
                !Double.isFinite(vx+vy+vz+surfaceY+damping))return ZERO;
        // Strong capture throughout the field, with a soft 20-block boundary.
        double power=clamp(settings.strength/100.,0,1)*f.phase*smooth((settings.radius-distance)/20.);
        if(power<1e-6)return ZERO;
        double horizontal=Math.hypot(dx,dz),ux=horizontal>1e-6?dx/horizontal:0,uz=horizontal>1e-6?dz/horizontal:0;
        double ring=f.mainRadius+9+Math.floorMod(lane,4)*2.5;
        double radialSpeed=clamp((horizontal-ring)*.10,-1.8,MAX_HORIZONTAL);
        double tangential=mix(1.65,.55,smooth((horizontal-100)/180.));
        double tx=-ux*radialSpeed-uz*tangential,tz=-uz*radialSpeed+ux*tangential;
        double height=Math.max(18,f.mainRadius*.95)+Math.floorMod(lane,5)*3;
        // Stable assignment prevents jumping between nearby rapidly moving
        // fragments. The capped velocity can lag the visual 15x orbit.
        int slot=Math.floorMod(lane,7)-1;
        Orb orb=slot>=0?f.secondaries[slot]:null;
        if(orb!=null&&f.collapse<.99){
            double ox=dx-orb.x,oz=dz-orb.z,dist=Math.hypot(ox,oz);
            double nx=dist>1e-6?ox/dist:Math.cos(lane),nz=dist>1e-6?oz/dist:Math.sin(lane);
            double localRing=orb.radius+6+Math.floorMod(lane,4)*2;
            double inward=clamp((dist-localRing)*.16,-1.6,MAX_HORIZONTAL);
            double spin=1.8;
            double localX=-nx*inward-nz*spin,localZ=-nz*inward+nx*spin;
            double localWeight=(1-smooth((horizontal-110)/100.))*(1-f.collapse);
            tx=mix(tx,localX,localWeight);tz=mix(tz,localZ,localWeight);
            height=mix(height,orb.y+orb.radius+12+Math.floorMod(lane,5)*2,localWeight);
        }
        // During convergence all orbital lanes spiral inward. No changes
        // to the existing impact kill cylinder or terrain cut.
        tx=mix(tx,-ux*MAX_HORIZONTAL,f.collapse);
        tz=mix(tz,-uz*MAX_HORIZONTAL,f.collapse);
        double speed=Math.hypot(tx,tz);
        if(speed>MAX_HORIZONTAL){tx*=MAX_HORIZONTAL/speed;tz*=MAX_HORIZONTAL/speed;}
        // Clear the local surface even on mountains, not merely the strike
        // elevation. Physical collisions still apply in caves and buildings.
        double goalY=Math.max(surfaceY+8,height*(1-.45*f.collapse));
        double ty=clamp((goalY-dy)*.23+.10,-.85,MAX_VERTICAL);
        // Time dilation damps deviations from orbital flow rather than
        // repeatedly erasing the lift and orbital velocity themselves.
        double blend=mix(.38,.68,1-clamp(damping,0,1));
        double ax=clamp((tx-vx)*blend,-MAX_ACCEL_XZ,MAX_ACCEL_XZ)*power;
        double az=clamp((tz-vz)*blend,-MAX_ACCEL_XZ,MAX_ACCEL_XZ)*power;
        double ay=clamp((ty-vy)*.55,-MAX_ACCEL_Y,MAX_ACCEL_Y)*power;
        return new Force(ax,ay,az);
    }
    private GravityField(){}
}
