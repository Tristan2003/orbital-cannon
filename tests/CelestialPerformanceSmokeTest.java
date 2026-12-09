package com.example.orbitalcannon.client;
public final class CelestialPerformanceSmokeTest{
    public static void main(String[] args){
        int last=40;
        for(int d=0;d<160;d++){
            int n=CelestialPerformance.sides(40,d*d);
            if(n>last||n<12)throw new AssertionError("LOD monotonic");
            last=n;
        }
        if(CelestialPerformance.sides(40,0)!=40||CelestialPerformance.sides(40,10000)!=12)throw new AssertionError("LOD endpoints");
        for(int q=1;q<=4;q++){
            if(!CelestialPerformance.significant(0,1,1,q))throw new AssertionError("near field");
            if(CelestialPerformance.significant(144,.03,.1,q))throw new AssertionError("tiny distant field");
        }
        System.out.println("PASS distance LOD and tiny-field culling");
    }
}
