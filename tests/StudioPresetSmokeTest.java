package com.example.orbitalcannon.client;

public final class StudioPresetSmokeTest {
    public static void main(String[] args)throws Exception{
        var defaults=StudioPreset.parse(StudioPreset.TEMPLATE);
        if(!defaults.equals(StudioPreset.DEFAULT)||defaults.holdTicks(240)!=0)throw new AssertionError("defaults");
        var custom=StudioPreset.parse("mainOrbRadius=15\nblackoutDuration=60\nrimBrightness=0\nsecondaryBurialPercent=50\nsecondaryOrbDistance=25\ncooldownSeconds=7.5\ndestroyBedrock=true\nlensingStrength=85\nlensingRadiusMultiplier=3.2\nsecondaryLensingStrength=45\ncollapseRefractionStrength=65\ngravityStrength=50\ngravityRadius=150\n");
        if(custom.mainOrbRadius()!=15||custom.holdTicks(240)!=800||custom.rimBrightness()!=0||custom.secondaryBurialPercent()!=50||custom.secondaryCenterHeight(5)!=0||custom.secondaryOrbDistance()!=25||custom.secondaryOrbitRadius(30,1)!=60||custom.cooldownSeconds()!=7.5||!custom.destroyBedrock()||custom.lensingStrength()!=85||custom.lensingRadiusMultiplier()!=3.2||custom.secondaryLensingStrength()!=45||custom.collapseRefractionStrength()!=65||custom.gravityStrength()!=50||custom.gravityRadius()!=150)throw new AssertionError("custom");
        if(Math.abs(defaults.secondaryCenterHeight(5)+.01)>1e-8||StudioPreset.parse("secondaryBurialPercent=90").secondaryCenterHeight(5)!=-4)throw new AssertionError("burial height");
        if(defaults.secondaryOrbDistance()!=50||defaults.secondaryOrbitRadius(30,1)!=88)throw new AssertionError("legacy orbit spacing");
        if(defaults.cooldownSeconds()!=0||StudioPreset.parse("cooldownSeconds=0").cooldownSeconds()!=0)throw new AssertionError("cooldown");
        if(!defaults.destroyBedrock()||StudioPreset.parse("").destroyBedrock())throw new AssertionError("bedrock protected by default");
        if(defaults.gravityStrength()!=100||defaults.gravityRadius()!=200||defaults.collapseRefractionStrength()!=100||defaults.secondaryLensingStrength()!=80||defaults.lensingStrength()!=100||defaults.lensingRadiusMultiplier()!=4||StudioPreset.parse("lensingStrength=0").lensingStrength()!=0)throw new AssertionError("lensing defaults");
        for(String bad:new String[]{"mainOrbRadius=NaN","burialPercent=91","secondaryBurialPercent=91","secondaryBurialPercent=-1","secondaryOrbDistance=-1","secondaryOrbDistance=101","secondaryOrbDistance=NaN","maximumOrbitalSpeed=0","blackoutDuration=abc","cooldownSeconds=-1","cooldownSeconds=121","cooldownSeconds=NaN","destroyBedrock=maybe","lensingStrength=101","lensingStrength=-1","lensingRadiusMultiplier=1","lensingRadiusMultiplier=4.1","lensingRadiusMultiplier=NaN","secondaryLensingStrength=101","secondaryLensingStrength=-1","secondaryLensingStrength=NaN","collapseRefractionStrength=-1","collapseRefractionStrength=101","collapseRefractionStrength=NaN","gravityStrength=-1","gravityStrength=101","gravityRadius=29","gravityRadius=201","gravityRadius=NaN"}){
            try{StudioPreset.parse(bad);throw new AssertionError("accepted "+bad);}
            catch(IllegalArgumentException expected){}
        }
        var dir=java.nio.file.Files.createTempDirectory("studio-preset-test");
        try{
            var path=dir.resolve("event-horizon-studio.properties");
            java.nio.file.Files.writeString(path,custom.serialize());
            StudioPreset.poll(dir,System.nanoTime(),System.out::println);
            if(!StudioPreset.current().equals(defaults))throw new AssertionError("external config bypassed lock");
            try{StudioPreset.save(dir,custom);throw new AssertionError("saved locked preset");}
            catch(java.io.IOException expected){}
            if(!java.nio.file.Files.readString(path).equals(custom.serialize()))throw new AssertionError("existing config modified");
        }finally{
            java.nio.file.Files.deleteIfExists(dir.resolve("event-horizon-studio.properties"));
            java.nio.file.Files.deleteIfExists(dir);
        }
        System.out.println("Studio preset defaults, validation, duration and save passed");
    }
}
