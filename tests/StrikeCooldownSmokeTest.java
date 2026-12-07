package com.example.orbitalcannon;
public final class StrikeCooldownSmokeTest {
    public static void main(String[] args)throws Exception{
        var dir=java.nio.file.Files.createTempDirectory("strike-cooldown");
        var file=dir.resolve("event-horizon-studio.properties");
        try{
            if(StrikeCooldown.readTicks(dir)!=900)throw new AssertionError("default");
            for(String value:new String[]{"0","7.5","45","120","-1","121","NaN","Infinity","abc"}){
                int expected=switch(value){case "0"->0;case "7.5"->150;case "120"->2400;default->900;};
                java.nio.file.Files.writeString(file,"cooldownSeconds="+value+"\n");
                if(StrikeCooldown.readTicks(dir)!=expected)throw new AssertionError(value);
            }
        }finally{
            java.nio.file.Files.deleteIfExists(file);java.nio.file.Files.deleteIfExists(dir);
        }
        System.out.println("PASS server cooldown defaults, live changes, bounds and invalid values");
    }
}
