package com.example.orbitalcannon.client;
import java.util.*;
public final class CelestialVolumesSmokeTest{
    public static void main(String[] args){
        var a=new ArrayList<CelestialVolumes.Field>();
        for(int kind=0;kind<6;kind++)for(double age=0;age<240;age+=.5){
            a.clear();CelestialVolumes.collect(a,kind,age,0,0,-25);
            if(a.size()>7)throw new AssertionError("volume count");
            for(var f:a)if(f.size()<=0||f.size()>25||f.strength()<=0||f.strength()>1||!Double.isFinite(f.distance()))throw new AssertionError("volume parameters");
        }
        a.clear();CelestialVolumes.collect(a,0,24,0,0,-25);
        if(!a.isEmpty())throw new AssertionError("beam before front");
        CelestialVolumes.collect(a,0,26,0,0,-25);
        if(a.size()!=2||a.get(0).size()!=25||a.get(0).y()!=25)throw new AssertionError("full shaft");
        a.clear();CelestialVolumes.collect(a,2,59,0,0,-25);
        if(a.size()!=1||a.get(0).size()!=18)throw new AssertionError("choir wave");
        a.clear();for(int i=0;i<16;i++)CelestialVolumes.collect(a,3,30,i,0,-25);
        for(int q=1;q<=4;q++)if(CelestialVolumes.bounded(a,q).size()!=8*q)throw new AssertionError("budget");
        System.out.println("PASS volumetric timelines and quality limits");
    }
}
