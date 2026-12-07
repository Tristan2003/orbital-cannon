package com.example.orbitalcannon;
public final class TimeDilationSmokeTest {
    static void near(double a,double b){if(Math.abs(a-b)>1e-9)throw new AssertionError(a+" != "+b);}
    public static void main(String[] args){
        double radius=200;
        near(TimeDilation.rate(140,10,radius),1);
        near(TimeDilation.rate(232,10,radius),.15);
        near(TimeDilation.rate(280,10,radius),.15);
        near(TimeDilation.rate(319,10,radius),.15);
        near(TimeDilation.rate(320,10,radius),1);
        near(TimeDilation.rate(232,200,radius),1);
        near(TimeDilation.rate(232,300,radius),1);
        near(TimeDilation.rate(232,Double.NaN,radius),1);
        for(int t=141;t<=232;t++){
            if(TimeDilation.rate(t,10,radius)>TimeDilation.rate(t-1,10,radius))
                throw new AssertionError("nonmonotonic build");
        }
        double prior=0;
        for(int d=0;d<=200;d++){
            double rate=TimeDilation.rate(232,d,radius);
            if(rate<.15-1e-9||rate>1||rate<prior)throw new AssertionError("distance falloff");
            prior=rate;
        }
        // Gravity keeps its existing timeline. It is still active during
        // convergence, but does not apply a new force in the silent hold.
        var s=GravityField.DEFAULT;
        double rate=TimeDilation.rate(230,20,radius);
        var pull=GravityField.force(s,GravityField.frame(230,20),0,20,0,0,0,0,0,0,rate);
        if(!(rate<.2&&pull.x()<0))throw new AssertionError("convergence steering lost");
        if(GravityField.force(s,GravityField.frame(280,20),0,20,0,0,0,0,0,0,.15)!=GravityField.ZERO)
            throw new AssertionError("gravity restarted during hold");
        System.out.println("PASS local motion damping, monotonic falloff, silent hold, impact release and gravity timeline");
    }
}
