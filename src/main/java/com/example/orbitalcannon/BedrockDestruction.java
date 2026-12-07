package com.example.orbitalcannon;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Explicit server-side opt-in; missing, malformed or unreadable settings protect bedrock. */
public final class BedrockDestruction {
    public static boolean parse(String value){
        return value!=null&&"true".equalsIgnoreCase(value.trim());
    }
    public static boolean read(Path config){
        try{
            Path file=config.resolve("event-horizon-studio.properties");
            if(!Files.isRegularFile(file)||Files.size(file)>16384)return false;
            Properties p=new Properties();
            try(var reader=Files.newBufferedReader(file)){p.load(reader);}
            return parse(p.getProperty("destroyBedrock"));
        }catch(Exception e){return false;}
    }
    public static boolean canRemove(boolean air,boolean bedrock,boolean enabled){
        return !air&&(!bedrock||enabled);
    }
    private BedrockDestruction(){}
}
