package com.example.orbitalcannon;

import java.util.Locale;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Spawns and animates vanilla block_display / item_display entities through the command system.
 * Displays are real 3D geometry rendered by the normal client (no client-side mod code needed),
 * and their transformations can be smoothly interpolated, which is what makes the huge beam,
 * energy walls and shock rings possible.
 *
 * If nothing shows up in-game, set DEBUG = true: command errors will then be printed to the server log.
 */
final class Disp {
    static final boolean DEBUG = false;

    private final ServerLevel level;
    private final Vec3 origin;
    private final String id;

    Disp(ServerLevel level, Vec3 origin, String id) {
        this.level = level;
        this.origin = origin;
        this.id = id;
    }

    // ------------------------------------------------------------------ commands
    private static void run(ServerLevel level, Vec3 at, String cmd) {
        MinecraftServer server = level.getServer();
        CommandSourceStack src = server.createCommandSourceStack().withLevel(level).withPosition(at);
        if (!DEBUG) src = src.withSuppressedOutput();
        server.getCommands().performPrefixedCommand(src, cmd);
    }

    private String tag(String name) { return "oc" + id + "_" + name; }

    private String common(String name, String xform) {
        return "Tags:[\"ocfx\",\"oc" + id + "\",\"" + tag(name) + "\"],"
                + "brightness:{sky:15,block:15},view_range:16f,width:400f,height:1200f,"
                + "transformation:" + xform;
    }

    void block(String name, String block, String xform) {
        run(level, origin, String.format(Locale.ROOT, "summon block_display %.3f %.3f %.3f {block_state:{Name:\"%s\"},%s}",
                origin.x, origin.y, origin.z, block, common(name, xform)));
    }

    void item(String name, String model, String xform) {
        run(level, origin, String.format(Locale.ROOT,
                "summon item_display %.3f %.3f %.3f {item:{id:\"minecraft:stick\",count:1,components:{\"minecraft:item_model\":\"%s\"}},item_display:\"none\",%s}",
                origin.x, origin.y, origin.z, model, common(name, xform)));
    }

    /** Smoothly interpolate an existing display to a new transformation over {@code ticks}. */
    void anim(String name, int ticks, String xform) {
        run(level, origin, "data merge entity @e[tag=" + tag(name) + ",limit=1] {start_interpolation:0,interpolation_duration:"
                + Math.max(1, ticks) + ",transformation:" + xform + "}");
    }

    void kill(String name) { run(level, origin, "kill @e[tag=" + tag(name) + "]"); }

    void killAll() { run(level, origin, "kill @e[tag=oc" + id + "]"); }

    /** Removes every effect entity in every dimension (server start/stop safety net). */
    static void killEverything(MinecraftServer server) {
        for (ServerLevel l : server.getAllLevels()) {
            try {
                run(l, Vec3.ZERO, "kill @e[tag=ocfx]");
            } catch (Exception ignored) {
            }
        }
    }

    // ------------------------------------------------------------------ transformation builders
    static String xform(double tx, double ty, double tz, double yaw, double sx, double sy, double sz) {
        double qy = Math.sin(yaw / 2), qw = Math.cos(yaw / 2);
        return String.format(Locale.ROOT,
                "{translation:[%.4ff,%.4ff,%.4ff],left_rotation:[0f,%.5ff,0f,%.5ff],scale:[%.4ff,%.4ff,%.4ff],right_rotation:[0f,0f,0f,1f]}",
                tx, ty, tz, qy, qw, sx, sy, sz);
    }

    /** A block_display prism (origin at its corner) re-centred on the strike axis, rotated about the vertical axis. */
    static String prism(double width, double height, double baseY, double angle) {
        double c = Math.cos(angle), s = Math.sin(angle), h = width / 2;
        double rx = h * c + h * s, rz = -h * s + h * c;
        return xform(-rx, baseY, -rz, angle, width, height, width);
    }

    /** Flat horizontal disc/ring (item models are centred on the entity). */
    static String flat(double size, double y, double angle) { return xform(0, y, 0, angle, size, 1, size); }

    /** Vertical square band, centred on (0, y, 0). */
    static String band(double size, double height, double y, double angle) { return xform(0, y, 0, angle, size, height, size); }

    static String orb(double size, double y) { return xform(0, y, 0, 0, size, size, size); }
}
