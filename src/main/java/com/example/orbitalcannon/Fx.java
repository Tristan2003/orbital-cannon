package com.example.orbitalcannon;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Small helpers so the strike code stays readable. */
final class Fx {
    private Fx() {}

    /**
     * Sends a particle to every player in the level, bypassing the normal 32-block limit
     * (override limiter = 512 blocks) so the beam is visible from far away.
     * If your mappings have no 'alwaysShow' boolean, delete the second 'true'.
     */
    static void particle(ServerLevel level, ParticleOptions p, double x, double y, double z,
                         int count, double dx, double dy, double dz, double speed) {
        for (ServerPlayer player : level.players()) {
            level.sendParticles(player, p, true, true, x, y, z, count, dx, dy, dz, speed);
        }
    }

    /** Volume above 1.0 extends audible range: range = volume * 16 blocks. */
    static void sound(ServerLevel level, Vec3 at, SoundEvent s, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, s, SoundSource.MASTER, volume, pitch);
    }

    static void sound(ServerLevel level, Vec3 at, Holder<SoundEvent> s, float volume, float pitch) {
        sound(level, at, s.value(), volume, pitch);
    }
}
