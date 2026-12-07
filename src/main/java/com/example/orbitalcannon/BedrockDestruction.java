package com.example.orbitalcannon;

import java.nio.file.Path;

/** Explicit server-side opt-in; missing, malformed or unreadable settings protect bedrock. */
public final class BedrockDestruction {
    public static boolean parse(String value){
        return value!=null&&"true".equalsIgnoreCase(value.trim());
    }
    public static boolean read(Path config){return LockedPreset.DESTROY_BEDROCK;}
    public static boolean canRemove(boolean air,boolean bedrock,boolean enabled){
        return !air&&(!bedrock||enabled);
    }
    private BedrockDestruction(){}
}
