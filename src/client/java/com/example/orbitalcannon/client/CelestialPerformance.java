package com.example.orbitalcannon.client;

/** Distance LOD is presentation only; preserve nearby selected quality. */
final class CelestialPerformance{
    private CelestialPerformance(){}
    static int sides(int requested,double squaredDistance){
        int cap=squaredDistance>96.*96.?12:squaredDistance>48.*48.?16:squaredDistance>24.*24.?24:40;
        return Math.max(12,Math.min(requested,cap));
    }
    static boolean significant(double distance,double bound,double strength,int quality){
        // Conservative projected angular size threshold; keep near/camera-inside fields.
        if(distance<=bound*2)return true;
        double threshold=switch(quality){case 1->.004;case 2->.0025;case 3->.0015;default->.001;};
        return bound*strength/Math.max(1,distance)>=threshold;
    }
}
