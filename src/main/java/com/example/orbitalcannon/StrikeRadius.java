package com.example.orbitalcannon;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Server-side snapshot. Radius is stored in tenths of a block, matching Studio. */
final class StrikeRadius {
    static final int DEFAULT=300, MIN=50, MAX=650;
    static int read(Path config){
        try{
            Path file=config.resolve("event-horizon-studio.properties");
            if(!Files.isRegularFile(file)||Files.size(file)>16384)return DEFAULT;
            Properties p=new Properties();
            try(var reader=Files.newBufferedReader(file)){p.load(reader);}
            return parse(p.getProperty("mainOrbRadius","30"));
        }catch(Exception e){return DEFAULT;}
    }
    static int parse(String value){
        try{
            double r=Double.parseDouble(value.trim());
            return Double.isFinite(r)&&r>=5&&r<=65?(int)Math.round(r*10):DEFAULT;
        }catch(RuntimeException e){return DEFAULT;}
    }
    private StrikeRadius(){}
}
