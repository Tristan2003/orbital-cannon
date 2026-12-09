package com.example.orbitalcannon.client;
public final class EdenPlasmaDesignSmokeTest {
    public static void main(String[] args){
        if(EdenPlasmaDesign.vertices()!=2304)throw new AssertionError("Vertex budget");
        for(int k=0;k<EdenPlasmaDesign.STREAMS;k++)for(int p=0;p<2;p++)for(int i=0;i<=EdenPlasmaDesign.SEGMENTS;i++)for(int e:new int[]{-1,1}){
            double t=i/(double)EdenPlasmaDesign.SEGMENTS;
            var a=EdenPlasmaDesign.point(k,t,e,p,0);
            var b=EdenPlasmaDesign.point(k,t,e,p,Math.PI*2);
            if(Math.abs(a.x()-b.x())+Math.abs(a.y()-b.y())+Math.abs(a.z()-b.z())>1e-5)throw new AssertionError("Loop seam");
            for(int f=0;f<16;f++){
                var q=EdenPlasmaDesign.point(k,t,e,p,f*Math.PI/8);
                double x=q.x()-.5,y=q.y()-.94,z=q.z()-.5;
                if(!Double.isFinite(x+y+z)||x*x+y*y+z*z>.50*.50)throw new AssertionError("Unbounded geometry");
            }
        }
        System.out.println("PASS bounded 2304-vertex plasma ribbons and seamless animation");
    }
}
