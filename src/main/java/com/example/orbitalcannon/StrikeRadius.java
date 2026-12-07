package com.example.orbitalcannon;

import java.nio.file.Path;

/** Server-side snapshot. Radius is stored in tenths of a block, matching Studio. */
final class StrikeRadius {
    static final int DEFAULT=(int)(LockedPreset.MAIN_RADIUS*10), MIN=50, MAX=650;
    static int read(Path config){return DEFAULT;}
    static int parse(String value){
        try{
            double r=Double.parseDouble(value.trim());
            return Double.isFinite(r)&&r>=5&&r<=65?(int)Math.round(r*10):DEFAULT;
        }catch(RuntimeException e){return DEFAULT;}
    }
    private StrikeRadius(){}
}
