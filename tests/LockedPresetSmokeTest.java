package com.example.orbitalcannon;
public final class LockedPresetSmokeTest {
    public static void main(String[] args)throws Exception{
        var dir=java.nio.file.Files.createTempDirectory("locked-preset");
        var path=dir.resolve("event-horizon-studio.properties");
        try{
            String edited="mainOrbRadius=65\ncooldownSeconds=45\ndestroyBedrock=false\ngravityStrength=0\ngravityRadius=30\n";
            java.nio.file.Files.writeString(path,edited);
            if(StrikeRadius.read(dir)!=200||StrikeCooldown.readTicks(dir)!=0||!BedrockDestruction.read(dir)
              ||GravityField.read(dir).strength()!=100||GravityField.read(dir).radius()!=200)
                throw new AssertionError("server config bypassed lock");
            if(!java.nio.file.Files.readString(path).equals(edited))throw new AssertionError("existing config overwritten");
            System.out.println("PASS authoritative fixed preset ignores external edits");
        }finally{java.nio.file.Files.deleteIfExists(path);java.nio.file.Files.deleteIfExists(dir);}
    }
}
