package com.example.orbitalcannon.client;

public final class StudioPresetSmokeTest {
    public static void main(String[] args)throws Exception{
        var defaults=StudioPreset.parse(StudioPreset.TEMPLATE);
        if(!defaults.equals(StudioPreset.DEFAULT)||defaults.holdTicks(240)!=400)throw new AssertionError("defaults");
        var custom=StudioPreset.parse("mainOrbRadius=15\nblackoutDuration=60\nrimBrightness=0\nsecondaryBurialPercent=50\n");
        if(custom.mainOrbRadius()!=15||custom.holdTicks(240)!=800||custom.rimBrightness()!=0||custom.secondaryBurialPercent()!=50||custom.secondaryCenterHeight(5)!=0)throw new AssertionError("custom");
        if(defaults.secondaryCenterHeight(5)!=5||StudioPreset.parse("secondaryBurialPercent=90").secondaryCenterHeight(5)!=-4)throw new AssertionError("burial height");
        for(String bad:new String[]{"mainOrbRadius=NaN","burialPercent=91","secondaryBurialPercent=91","secondaryBurialPercent=-1","maximumOrbitalSpeed=0","blackoutDuration=abc"}){
            try{StudioPreset.parse(bad);throw new AssertionError("accepted "+bad);}
            catch(IllegalArgumentException expected){}
        }
        var dir=java.nio.file.Files.createTempDirectory("studio-preset-test");
        try{
            StudioPreset.save(dir,custom);
            if(!StudioPreset.current().equals(custom))throw new AssertionError("save current");
            if(!StudioPreset.parse(java.nio.file.Files.readString(dir.resolve("event-horizon-studio.properties"))).equals(custom))throw new AssertionError("save roundtrip");
        }finally{
            java.nio.file.Files.deleteIfExists(dir.resolve("event-horizon-studio.properties"));
            java.nio.file.Files.deleteIfExists(dir);
        }
        System.out.println("Studio preset defaults, validation, duration and save passed");
    }
}
