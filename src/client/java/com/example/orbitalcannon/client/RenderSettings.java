package com.example.orbitalcannon.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Restart Minecraft after changing these options. */
record RenderSettings(Mode mode, Quality quality, boolean preview, boolean experimentalShader, boolean cinematicBlackout, boolean realisticPortal, boolean depthAwareEclipse, boolean cameraShake) {
    enum Mode { AUTO, GPU, VANILLA }
    enum Quality {
        PERFORMANCE(12), HIGH(24), ULTRA(40), CINEMATIC(64);
        final int sides;
        Quality(int sides) { this.sides = sides; }
    }
    private static final Logger LOG = LoggerFactory.getLogger("OrbitalCannon/GPU");
    static RenderSettings load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("orbitalcannon-render.properties");
        Properties p = new Properties();
        p.setProperty("mode", "AUTO");
        p.setProperty("quality", "HIGH");
        p.setProperty("preview", "true");
        p.setProperty("experimentalShader", "false");
        p.setProperty("cinematicBlackout", "true");
        p.setProperty("realisticPortal", "true");
        p.setProperty("depthAwareEclipse", "true");
        p.setProperty("cameraShake", "true");
        try {
            if (Files.exists(file)) {
                try (var in = Files.newInputStream(file)) { p.load(in); }
            } else {
                Files.createDirectories(file.getParent());
                try (var out = Files.newOutputStream(file)) { p.store(out, "Event Horizon V2 - experimentalShader=true enables optional runtime rift; restart after editing"); }
            }
        } catch (Exception e) { LOG.warn("Cannot read/write render settings; using available defaults", e); }
        return new RenderSettings(parse(Mode.class,p.getProperty("mode"),Mode.AUTO),
                parse(Quality.class,p.getProperty("quality"),Quality.HIGH),
                Boolean.parseBoolean(p.getProperty("preview")),Boolean.parseBoolean(p.getProperty("experimentalShader")),Boolean.parseBoolean(p.getProperty("cinematicBlackout")),Boolean.parseBoolean(p.getProperty("realisticPortal")),Boolean.parseBoolean(p.getProperty("depthAwareEclipse")),Boolean.parseBoolean(p.getProperty("cameraShake")));
    }
    private static <T extends Enum<T>> T parse(Class<T> type, String value, T fallback) {
        try { return Enum.valueOf(type,value.trim().toUpperCase(Locale.ROOT)); }
        catch (RuntimeException e) { LOG.warn("Invalid render option {}; using {}",value,fallback); return fallback; }
    }
}
