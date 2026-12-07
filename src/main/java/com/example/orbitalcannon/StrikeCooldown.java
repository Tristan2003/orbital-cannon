package com.example.orbitalcannon;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Read the local server's configuration on each successful activation.
 * A remote client cannot change a dedicated server's cooldown. */
final class StrikeCooldown {
    static final int DEFAULT_TICKS=45*20;
    static int readTicks(Path configDir){
        Path file=configDir.resolve("event-horizon-studio.properties");
        try{
            if(!Files.isRegularFile(file)||Files.size(file)>16384)return DEFAULT_TICKS;
            Properties properties=new Properties();
            try(var reader=Files.newBufferedReader(file)){properties.load(reader);}
            return parseTicks(properties.getProperty("cooldownSeconds","45"));
        }catch(Exception e){return DEFAULT_TICKS;}
    }
    static int parseTicks(String value){
        try{
            double seconds=Double.parseDouble(value.trim());
            if(!Double.isFinite(seconds)||seconds<0||seconds>120)return DEFAULT_TICKS;
            return (int)Math.round(seconds*20);
        }catch(RuntimeException e){return DEFAULT_TICKS;}
    }
    private StrikeCooldown(){}
}
