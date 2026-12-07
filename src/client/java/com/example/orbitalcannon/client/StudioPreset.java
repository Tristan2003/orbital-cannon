package com.example.orbitalcannon.client;

import java.io.IOException;
import com.example.orbitalcannon.LockedPreset;
import java.nio.file.Path;
import java.util.Properties;

/** Studio settings, including the local server's cooldown. Invalid edits are rejected as a whole. */
record StudioPreset(double mainOrbRadius, double burialPercent, double secondaryOrbRadius,
                    double maximumOrbitalSpeed, double rimBrightness, double blackoutDuration, double secondaryBurialPercent, double secondaryOrbDistance, double cooldownSeconds, boolean destroyBedrock, double lensingStrength, double lensingRadiusMultiplier, double secondaryLensingStrength, double collapseRefractionStrength, double gravityStrength, double gravityRadius) {
    static final StudioPreset DEFAULT = new StudioPreset(
        LockedPreset.MAIN_RADIUS,LockedPreset.MAIN_BURIAL,LockedPreset.SECONDARY_RADIUS,
        LockedPreset.ORBIT_SPEED,LockedPreset.RIM_BRIGHTNESS,LockedPreset.BLACKOUT_DURATION,
        LockedPreset.SECONDARY_BURIAL,LockedPreset.SECONDARY_DISTANCE,LockedPreset.COOLDOWN_SECONDS,
        LockedPreset.DESTROY_BEDROCK,LockedPreset.LENSING_STRENGTH,LockedPreset.LENSING_RADIUS,
        LockedPreset.SECONDARY_LENSING,LockedPreset.COLLAPSE_REFRACTION,LockedPreset.GRAVITY_STRENGTH,LockedPreset.GRAVITY_RADIUS);
    static StudioPreset current(){return DEFAULT;}
    static final String TEMPLATE = """
        # Event Horizon Studio - locked release preset (read-only reference).
        mainOrbRadius=20
        burialPercent=50
        secondaryOrbRadius=8
        secondaryBurialPercent=50.1
        secondaryOrbDistance=50
        maximumOrbitalSpeed=15
        rimBrightness=100
        blackoutDuration=20
        cooldownSeconds=0
        destroyBedrock=true
        lensingStrength=100
        lensingRadiusMultiplier=4
        secondaryLensingStrength=80
        collapseRefractionStrength=100
        gravityStrength=100
        gravityRadius=500
        """;
    static StudioPreset parse(String text) throws IOException {
        Properties p=new Properties();
        p.load(new java.io.StringReader(text));
        return new StudioPreset(value(p,"mainOrbRadius",30,5,65),
                value(p,"burialPercent",50,0,90),
                value(p,"secondaryOrbRadius",5,1,8),
                value(p,"maximumOrbitalSpeed",9,1,15),
                value(p,"rimBrightness",100,0,100),
                value(p,"blackoutDuration",40,20,60),
                value(p,"secondaryBurialPercent",0,0,90),
                value(p,"secondaryOrbDistance",1,0,100),
                value(p,"cooldownSeconds",45,0,120),
                booleanValue(p,"destroyBedrock"),
                value(p,"lensingStrength",70,0,100),
                value(p,"lensingRadiusMultiplier",2.5,1.2,4),
                value(p,"secondaryLensingStrength",80,0,100),
                value(p,"collapseRefractionStrength",90,0,100),
                value(p,"gravityStrength",100,0,100),
                value(p,"gravityRadius",500,30,500));
    }
    private static boolean booleanValue(Properties p,String key){
        String v=p.getProperty(key,"false").trim();
        if(!v.equalsIgnoreCase("true")&&!v.equalsIgnoreCase("false"))throw new IllegalArgumentException(key+" must be true or false");
        return Boolean.parseBoolean(v);
    }
    private static double value(Properties p,String key,double fallback,double min,double max){
        double n=Double.parseDouble(p.getProperty(key,Double.toString(fallback)).trim());
        if(!Double.isFinite(n)||n<min||n>max)throw new IllegalArgumentException(key+" must be "+min+".."+max);
        return n;
    }
    // The locked release ignores external preset files, retaining them unchanged.
    static void poll(Path config,long now,java.util.function.Consumer<String> log){}
    String serialize(){
        return "# Event Horizon Studio - locked release preset (read-only reference).\n"
                +"mainOrbRadius="+mainOrbRadius+"\n"
                +"burialPercent="+burialPercent+"\n"
                +"secondaryOrbRadius="+secondaryOrbRadius+"\n"
                +"secondaryBurialPercent="+secondaryBurialPercent+"\n"
                +"secondaryOrbDistance="+secondaryOrbDistance+"\n"
                +"maximumOrbitalSpeed="+maximumOrbitalSpeed+"\n"
                +"rimBrightness="+rimBrightness+"\n"
                +"blackoutDuration="+blackoutDuration+"\n"
                +"cooldownSeconds="+cooldownSeconds+"\n"
                +"destroyBedrock="+destroyBedrock+"\n"
                +"lensingStrength="+lensingStrength+"\n"
                +"lensingRadiusMultiplier="+lensingRadiusMultiplier+"\n"
                +"secondaryLensingStrength="+secondaryLensingStrength+"\n"
                +"collapseRefractionStrength="+collapseRefractionStrength+"\n"
                +"gravityStrength="+gravityStrength+"\n"
                +"gravityRadius="+gravityRadius+"\n";
    }
    static void save(Path config,StudioPreset candidate)throws IOException{
        throw new IOException("Studio preset is locked in this release");
    }
    /** Horizontal gap between nominal orb edges before the inward collapse. */
    double secondaryOrbitRadius(double mainRadius,double unit){
        return mainRadius+unit*(secondaryOrbRadius+secondaryOrbDistance);
    }
    double secondaryCenterHeight(double radius){return radius*(1-2*secondaryBurialPercent/100);}
    double holdTicks(double charge){return Math.max(0,blackoutDuration*20-charge-CinematicBlackout.RECOVERY_TICKS);}
}
