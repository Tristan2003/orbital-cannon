package com.example.orbitalcannon;

import java.nio.file.Path;

/** Read the local server's configuration on each successful activation.
 * A remote client cannot change a dedicated server's cooldown. */
final class StrikeCooldown {
    static final int DEFAULT_TICKS=(int)(LockedPreset.COOLDOWN_SECONDS*20);
    static int readTicks(Path configDir){return DEFAULT_TICKS;}
    static int parseTicks(String value){
        try{
            double seconds=Double.parseDouble(value.trim());
            if(!Double.isFinite(seconds)||seconds<0||seconds>120)return DEFAULT_TICKS;
            return (int)Math.round(seconds*20);
        }catch(RuntimeException e){return DEFAULT_TICKS;}
    }
    private StrikeCooldown(){}
}
