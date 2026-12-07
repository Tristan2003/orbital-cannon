package com.example.orbitalcannon.client;

/** Standalone mesh validation, no Minecraft dependencies. */
public final class RiftVisualsSmokeTest {
    public static void main(String[] args) {
        long frames=0, total=0;
        int max=0;
        for(int sides:new int[]{12,24,40,64}) {
            int presetMax=0;
            for(boolean preview:new boolean[]{false,true}) {
                double charge=preview?120:240, h=preview?10:160, u=preview?.19:1;
                for(double t=0;t<charge+160;t+=.25) {
                    int[] count={0};
                    RiftVisuals.mesh((x,y,z,r,g,b,a)->{
                        if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)) throw new AssertionError("Non-finite position");
                        for(float c:new float[]{r,g,b,a}) if(!Float.isFinite(c)||c<0||c>1) throw new AssertionError("Invalid vertex color");
                        if(Math.abs(x)>1000||Math.abs(y)>1000||Math.abs(z)>1000) throw new AssertionError("Out-of-bounds local position");
                        count[0]++;
                    },new RiftVisuals.Frame(t,charge,h,u,sides),0,0,0);
                    if(count[0]==0||count[0]%4!=0||count[0]>16000) throw new AssertionError("Invalid quad count: "+count[0]+" at "+t);
                    frames++; total+=count[0]; max=Math.max(max,count[0]); presetMax=Math.max(presetMax,count[0]);
                }
            }
            System.out.println("PASS sides="+sides+" peak vertices per effect="+presetMax);
        }
        System.out.println("PASS frames="+frames+", total vertices="+total+", peak vertices per effect="+max);
    }
}
