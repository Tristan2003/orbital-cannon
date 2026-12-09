package com.example.orbitalcannon.client;
/** Bounded camera-relative approximation of the held singularity.
 * Separate from the GeckoLib model transform; tune with runtime screenshots. */
final class EdenLensPose {
    record Pose(double x,double y,double z,double radius){}
    static Pose relative(double yaw,double pitch,boolean left,boolean using,double bob){
        double sin=Math.sin(yaw),cos=Math.cos(yaw),sp=Math.sin(pitch),cp=Math.cos(pitch);
        double side=left?-.43:.43,forward=using?.95:1.05,up=-.22+bob;
        // Minecraft yaw zero looks +Z; camera right is -X.
        double fx=-sin*cp,fy=-sp,fz=cos*cp;
        double rx=-cos,rz=-sin,ux=-sin*sp,uy=cp,uz=cos*sp;
        return new Pose(fx*forward+rx*side+ux*up,fy*forward+uy*up,fz*forward+rz*side+uz*up,.115);
    }
    private EdenLensPose(){}
}
