package com.example.orbitalcannon.client;

public final class StudioPresetSmokeTest {
    public static void main(String[] args)throws Exception{
        var defaults=StudioPreset.parse(StudioPreset.TEMPLATE);
        if(!defaults.equals(StudioPreset.DEFAULT)||defaults.holdTicks(240)!=400)throw new AssertionError("defaults");
        var custom=StudioPreset.parse("mainOrbRadius=15\nblackoutDuration=60\nrimBrightness=0\n");
        if(custom.mainOrbRadius()!=15||custom.holdTicks(240)!=800||custom.rimBrightness()!=0)throw new AssertionError("custom");
        for(String bad:new String[]{"mainOrbRadius=NaN","burialPercent=91","maximumOrbitalSpeed=0","blackoutDuration=abc"}){
            try{StudioPreset.parse(bad);throw new AssertionError("accepted "+bad);}
            catch(IllegalArgumentException expected){}
        }
        System.out.println("Studio preset defaults, validation and duration passed");
    }
}
