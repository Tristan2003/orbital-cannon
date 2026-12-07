package com.example.orbitalcannon;

import java.nio.file.Files;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;

/** Original synthesized anime-style sound bank.
 * Authoritative server timeline. No per-tick looping sounds or command spam. */
final class OrbitalAudio {
    private final ServerLevel level;
    private final Vec3 center;
    private final double orbit, speed;
    OrbitalAudio(ServerLevel level,Vec3 center,double mainRadius){
        this.level=level;this.center=center;
        var properties=new Properties();
        try{
            var path=FabricLoader.getInstance().getConfigDir().resolve("event-horizon-studio.properties");
            if(Files.isRegularFile(path)&&Files.size(path)<=16384)
                try(var reader=Files.newBufferedReader(path)){properties.load(reader);}
        }catch(Exception ignored){}
        orbit=mainRadius
             +setting(properties,"secondaryOrbRadius",5,1,8)
             +setting(properties,"secondaryOrbDistance",1,0,100);
        speed=setting(properties,"maximumOrbitalSpeed",9,1,15);
    }
    private static double setting(Properties p,String key,double fallback,double min,double max){
        try{
            double value=Double.parseDouble(p.getProperty(key,Double.toString(fallback)));
            return Double.isFinite(value)&&value>=min&&value<=max?value:fallback;
        }catch(RuntimeException e){return fallback;}
    }
    private void play(SoundEvent event,Vec3 at,float volume,float pitch){
        Fx.sound(level,at,event,volume,pitch);
    }
    private void play(SoundEvent event,float volume,float pitch){play(event,center,volume,pitch);}
    private Vec3 landing(int i,int charge){
        double angle=OrbitalAudioTimeline.landingAngle(i,charge,speed);
        return center.add(Math.cos(angle)*orbit,0,Math.sin(angle)*orbit);
    }
    void tick(int age,int charge){
        int formation=(int)StrikeTimeline.formation(charge);
        // Original charge is 11.05s at natural pitch.
        if(age==0)play(OrbitalSounds.CHARGE,.83f,1f);
        // Two low, quiet layers underpin the charge without drowning out formation.
        if(age==24)play(OrbitalSounds.GRAVITY_BED,.44f,1f);
        if(age==118)play(OrbitalSounds.GRAVITY_BED,.36f,1f);
        for(int i=0;i<OrbitalAudioTimeline.ORBS;i++){
            int arrival=OrbitalAudioTimeline.arrival(i);
            if(age==arrival-8)play(OrbitalSounds.SHAFT_FALL,landing(i,formation),.84f,1f);
            if(age==arrival){
                Vec3 at=landing(i,formation);
                play(OrbitalSounds.SHAFT_CONTACT,at,.74f,.92f+i*.04f);
                play(OrbitalSounds.ORB_SNAP,at,.39f,1.05f+i*.06f);
            }
        }
        // Heartbeat accelerates as the orbit reaches maximum angular velocity.
        for(int i=0;i<OrbitalAudioTimeline.PULSES.length;i++){
            if(age==OrbitalAudioTimeline.PULSES[i])
                play(OrbitalSounds.HEART_PULSE,.48f+i*.025f,.85f+i*.07f);
        }
        // Inward vacuum sweep finishes just before the silent hold.
        if(age==formation-40)play(OrbitalSounds.IMPLOSION_PULL,.76f,1f);
        if(age==charge){
            // Original sub-bass release and sharp electrical transient.
            play(OrbitalSounds.BLAST,.91f,1f);
            play(OrbitalSounds.DISCHARGE_CRACK,.62f,1f);
        }
        // Offset the thunder tail to avoid summing every transient on the same sample.
        if(age==charge+3)play(OrbitalSounds.DISCHARGE_THUNDER,.60f,1f);
        if(age==charge+16)play(OrbitalSounds.AFTERMATH,.37f,1f);
    }
}
