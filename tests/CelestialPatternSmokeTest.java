package com.example.orbitalcannon;
public final class CelestialPatternSmokeTest {
    public static void main(String[] args){
        double previous=0;
        for(int age=36;age<60;age++){
            double r=CelestialPattern.waveRadius(age);
            if(r<=previous||r>18)throw new AssertionError("wave");
            previous=r;
        }
        if(previous!=18)throw new AssertionError("full radius");
        var a=CelestialPattern.choirNode(0,0);
        var b=CelestialPattern.choirNode(36,0);
        if(Math.hypot(b.x(),b.z())>=Math.hypot(a.x(),a.z())||Math.hypot(b.x(),b.z())>.31)throw new AssertionError("convergence");
        for(int i=0;i<6;i++)for(int age=0;age<240;age++){
            var q=CelestialPattern.cherubNode(age,i);
            double r=Math.hypot(q.x(),q.z());
            if(r<2.19||r>2.61||q.y()<1.74||q.y()>2.46)throw new AssertionError("orbit bounds");
        }
        System.out.println("PASS choir convergence, shockwave radius and cherub orbit bounds");
    }
}
