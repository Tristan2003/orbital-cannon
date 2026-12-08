package com.example.orbitalcannon.client;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;
/** Independent client preference; never edits the locked combat preset. */
final class RelicPreferences {
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("orbitalcannon-relic.properties");
    private static boolean hud=true,recoil=true,edenLensing=true,edenPlasma=true;
    private RelicPreferences(){}
    static void load(){
        Properties p=new Properties();
        try{
            if(Files.exists(FILE))try(var in=Files.newInputStream(FILE)){p.load(in);}
            hud=Boolean.parseBoolean(p.getProperty("hud","true"));
            recoil=Boolean.parseBoolean(p.getProperty("recoil","true"));
            edenLensing=Boolean.parseBoolean(p.getProperty("edenLensing","true"));
            edenPlasma=Boolean.parseBoolean(p.getProperty("edenPlasma","true"));
        }catch(Exception e){LoggerFactory.getLogger("OrbitalCannon").warn("Unable to load relic preferences",e);}
    }
    static boolean hud(){return hud;}
    static boolean recoil(){return recoil;}
    static boolean edenLensing(){return edenLensing;}
    static boolean edenPlasma(){return edenPlasma;}
    static void toggleEdenLensing(){edenLensing=!edenLensing;save();}
    static void toggleHud(){
        hud=!hud;save();
    }
    private static void save(){
        Properties p=new Properties();
        p.setProperty("hud",Boolean.toString(hud));p.setProperty("recoil",Boolean.toString(recoil));p.setProperty("edenLensing",Boolean.toString(edenLensing));p.setProperty("edenPlasma",Boolean.toString(edenPlasma));
        try{
            Files.createDirectories(FILE.getParent());
            try(var out=Files.newOutputStream(FILE)){p.store(out,"Event Horizon client presentation");}
        }catch(Exception e){LoggerFactory.getLogger("OrbitalCannon").warn("Unable to save relic preferences",e);}
    }
}
