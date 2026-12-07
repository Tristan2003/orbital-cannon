package com.example.orbitalcannon.client;

public final class EclipseSpectacleSmokeTest {
    public static void main(String[] args) {
        long frames=0,vertices=0; int peak=0;
        for(int n:new int[]{12,24,40,64}) {
            int presetPeak=0;
            for(boolean miniature:new boolean[]{false,true}) {
                double charge=miniature?120:240, h=miniature?10:160,u=miniature?.19:1;
                for(double t=0;t<charge+160;t+=.25) {
                    int[] count={0};
                    RiftVisuals.Sink validate=(x,y,z,r,g,b,a)->{
                        if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))throw new AssertionError("Nonfinite position");
                        if(Math.abs(x)>1000||Math.abs(y)>1000||Math.abs(z)>1000)throw new AssertionError("Bounds");
                        for(float c:new float[]{r,g,b,a})if(!Float.isFinite(c)||c<0||c>1)throw new AssertionError("Color");
                        count[0]++;
                    };
                    var frame=new RiftVisuals.Frame(t,charge,h,u,n);
                    RiftVisuals.mesh(validate,frame,0,0,0);
                    int baseline=count[0];
                    EclipseSpectacle.mesh(validate,frame,0,0,0);
                    if(count[0]%4!=0||count[0]>24000)throw new AssertionError("Invalid combined mesh size "+count[0]);
                    if((t==0||t>=charge+100)&&count[0]!=baseline)throw new AssertionError("Effect outside active interval");
                    if(t==charge*.75&&count[0]<=baseline)throw new AssertionError("Missing corona");
                    if(t==charge+8&&count[0]<=baseline)throw new AssertionError("Missing impact");
                    frames++;vertices+=count[0];peak=Math.max(peak,count[0]);presetPeak=Math.max(presetPeak,count[0]);
                }
            }
            System.out.println("PASS combined sides="+n+" peak="+presetPeak);
        }
        // The same world-relative translation applies to every vertex; no screen-pinned geometry.
        for(double t:new double[]{80,180,230,245,275,315}) {
            var f=new RiftVisuals.Frame(t,240,160,1,64);
            var a=new java.util.ArrayList<double[]>();
            EclipseSpectacle.mesh((x,y,z,r,g,b,alpha)->a.add(new double[]{x,y,z,r,g,b,alpha}),f,0,0,0);
            int[] i={0};
            EclipseSpectacle.mesh((x,y,z,r,g,b,alpha)->{
                double[] p=a.get(i[0]++);
                if(Math.abs(x-p[0]-37.5)>1e-8||Math.abs(y-p[1]+12)>1e-8||Math.abs(z-p[2]-91.25)>1e-8||r!=p[3]||g!=p[4]||b!=p[5]||alpha!=p[6])throw new AssertionError("Translation/color");
            },f,37.5,-12,91.25);
            if(i[0]!=a.size())throw new AssertionError("Translation vertex count");
        }
        System.out.println("PASS combined eclipse frames="+frames+", total vertices="+vertices+", peak="+peak+", world translation tests=6");
    }
}
