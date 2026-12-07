package com.example.orbitalcannon.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Studio settings, including the local server's cooldown. Invalid edits are rejected as a whole. */
record StudioPreset(double mainOrbRadius, double burialPercent, double secondaryOrbRadius,
                    double maximumOrbitalSpeed, double rimBrightness, double blackoutDuration, double secondaryBurialPercent, double secondaryOrbDistance, double cooldownSeconds, boolean destroyBedrock, double lensingStrength, double lensingRadiusMultiplier, double secondaryLensingStrength, double collapseRefractionStrength, double gravityStrength, double gravityRadius) {
    static final StudioPreset DEFAULT = new StudioPreset(30,50,5,9,100,40,0,1,45,false,70,2.5,80,90,80,120);
    private static volatile StudioPreset current = DEFAULT;
    private static long nextPoll;
    private static String attempted;
    static StudioPreset current(){return current;}
    static final String TEMPLATE = """
        # Event Horizon Studio - save to apply while Minecraft is running.
        mainOrbRadius=30
        burialPercent=50
        secondaryOrbRadius=5
        secondaryBurialPercent=0
        secondaryOrbDistance=1
        maximumOrbitalSpeed=9
        rimBrightness=100
        blackoutDuration=40
        cooldownSeconds=45
        destroyBedrock=false
        lensingStrength=70
        lensingRadiusMultiplier=2.5
        secondaryLensingStrength=80
        collapseRefractionStrength=90
        gravityStrength=80
        gravityRadius=120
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
                value(p,"gravityStrength",80,0,100),
                value(p,"gravityRadius",120,30,200));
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
    static void poll(Path config,long now,java.util.function.Consumer<String> log){
        if(now<nextPoll)return;
        nextPoll=now+1_000_000_000L;
        try {
            Path file=config.resolve("event-horizon-studio.properties");
            Files.createDirectories(config);
            if(!Files.exists(file))Files.writeString(file,TEMPLATE,java.nio.file.StandardOpenOption.CREATE_NEW);
            if(Files.size(file)>16384)throw new IOException("Studio preset too large");
            String text=Files.readString(file);
            if(text.equals(attempted))return;
            attempted=text;
            StudioPreset parsed=parse(text);
            current=parsed;
            log.accept("Studio preset applied: "+parsed);
        }catch(Exception e){
            log.accept("Studio preset not applied (keeping previous values): "+e.getMessage());
        }
    }
    String serialize(){
        return "# Event Horizon Studio - save to apply while Minecraft is running.\n"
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
    /** Publish the snapshot only after a complete validated file is saved. */
    static void save(Path config,StudioPreset candidate)throws IOException{
        String text=candidate.serialize();
        StudioPreset checked=parse(text);
        Files.createDirectories(config);
        Path target=config.resolve("event-horizon-studio.properties");
        Path temp=Files.createTempFile(config,"studio-preset-",".tmp");
        try{
            Files.writeString(temp,text);
            try{
                Files.move(temp,target,java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }catch(java.nio.file.AtomicMoveNotSupportedException e){
                Files.move(temp,target,java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            current=checked;attempted=text;
        }finally{Files.deleteIfExists(temp);}
    }
    /** Horizontal gap between nominal orb edges before the inward collapse. */
    double secondaryOrbitRadius(double mainRadius,double unit){
        return mainRadius+unit*(secondaryOrbRadius+secondaryOrbDistance);
    }
    double secondaryCenterHeight(double radius){return radius*(1-2*secondaryBurialPercent/100);}
    double holdTicks(double charge){return Math.max(0,blackoutDuration*20-charge-CinematicBlackout.RECOVERY_TICKS);}
}
