package com.example.orbitalcannon.client;
public class DivineAimFrameSmokeTest {
    static double dot(double[] a,int i,int j){return a[i]*a[j]+a[i+1]*a[j+1]+a[i+2]*a[j+2];}
    static void near(double a,double b){if(Math.abs(a-b)>1e-9)throw new AssertionError(a+" != "+b);}
    public static void main(String[] args){
        for(int yaw=-180;yaw<=180;yaw+=15)for(int pitch=-90;pitch<=90;pitch+=5){
            double p=Math.toRadians(pitch),q=Math.toRadians(yaw);
            double x=-Math.sin(q)*Math.cos(p),y=-Math.sin(p),z=Math.cos(q)*Math.cos(p);
            double[] b=DivineAimFrame.basis(x,y,z);
            for(int i=0;i<9;i+=3){near(dot(b,i,i),1);for(int j=i+3;j<9;j+=3)near(dot(b,i,j),0);}
            near(b[6],x);near(b[7],y);near(b[8],z);
            // Center of the wave must be above/below the origin when aimed up/down.
            if(pitch<0&&b[7]*5<=0||pitch>0&&b[7]*5>=0)throw new AssertionError("lost pitch");
        }
        System.out.println("PASS full aim pitch, yaw and stable vertical basis");
    }
}
