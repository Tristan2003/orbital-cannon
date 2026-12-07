package com.example.orbitalcannon;
public final class BedrockDestructionSmokeTest {
    public static void main(String[] args)throws Exception{
        var dir=java.nio.file.Files.createTempDirectory("bedrock-toggle");
        var file=dir.resolve("event-horizon-studio.properties");
        try{
            if(BedrockDestruction.read(dir))throw new AssertionError("missing config");
            for(String v:new String[]{"true","false","TRUE","maybe","1",""}){
                java.nio.file.Files.writeString(file,"destroyBedrock="+v+"\n");
                boolean expected=v.equalsIgnoreCase("true");
                if(BedrockDestruction.read(dir)!=expected)throw new AssertionError(v);
            }
            for(boolean enabled:new boolean[]{false,true}){
                if(BedrockDestruction.canRemove(true,false,enabled)||!BedrockDestruction.canRemove(false,false,enabled)||BedrockDestruction.canRemove(false,true,enabled)!=enabled)
                    throw new AssertionError("block removal policy");
            }
        }finally{
            java.nio.file.Files.deleteIfExists(file);
            java.nio.file.Files.deleteIfExists(dir);
        }
        System.out.println("PASS bedrock opt-in, missing config, invalid input and removal policy");
    }
}
