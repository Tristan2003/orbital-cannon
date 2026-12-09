package com.example.orbitalcannon.client;
import java.util.*;
public final class CelestialOpticsSmokeTest{
    public static void main(String[] args){
        var a=new ArrayList<CelestialOptics.Lens>();
        for(int k=0;k<6;k++)for(int age=0;age<240;age++){
            a.clear();CelestialOptics.collect(a,k,age,4,0,-24);
            if(a.size()>11)throw new AssertionError("per-cast field limit");
            for(var l:a)if(!Double.isFinite(l.distance())||l.radius()<=0||l.strength()<=0||l.strength()>1)throw new AssertionError("invalid lens");
        }
        a.clear();CelestialOptics.collect(a,3,30,0,0,-20);
        if(a.size()!=6)throw new AssertionError("missing cherubs");
        a.clear();CelestialOptics.collect(a,0,24,0,0,-20);
        if(!a.isEmpty())throw new AssertionError("shaft before descending front");
        CelestialOptics.collect(a,0,26,0,0,-20);
        if(a.size()!=11)throw new AssertionError("shaft coverage");
        a.clear();for(int i=0;i<16;i++)CelestialOptics.collect(a,3,30,i,0,-20);
        for(int q=1;q<=4;q++){
            var b=CelestialOptics.bounded(a,q);
            if(b.size()!=new int[]{12,24,40,56}[q-1])throw new AssertionError("budget");
            for(int i=1;i<b.size();i++)if(b.get(i-1).distance()<b.get(i).distance())throw new AssertionError("depth order");
        }
        a.clear();CelestialOptics.collect(a,1,121,0,0,-20);
        if(!a.isEmpty())throw new AssertionError("lens did not retire");
        System.out.println("PASS optical geometry, moving centers, beam front, limits and retirement");
    }
}
