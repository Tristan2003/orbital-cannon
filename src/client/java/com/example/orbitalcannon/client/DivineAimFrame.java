package com.example.orbitalcannon.client;
/** World-anchored, orthonormal aim basis. Forward includes pitch. */
final class DivineAimFrame {
    static double[] basis(double x,double y,double z){
        double len=Math.sqrt(x*x+y*y+z*z);
        if(!Double.isFinite(len)||len<1e-8){x=0;y=0;z=1;len=1;}
        x/=len;y/=len;z/=len;
        double h=Math.hypot(x,z);
        double rx=h>1e-8?z/h:1,rz=h>1e-8?-x/h:0;
        double ux=y*rz,uy=z*rx-x*rz,uz=-y*rx;
        return new double[]{rx,0,rz,ux,uy,uz,x,y,z};
    }
    private DivineAimFrame(){}
}
