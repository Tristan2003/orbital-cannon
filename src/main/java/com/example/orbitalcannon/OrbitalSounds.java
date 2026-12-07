package com.example.orbitalcannon;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Custom synthesized sounds (see assets/orbitalcannon/sounds + sounds.json). */
public final class OrbitalSounds {
    private OrbitalSounds() {}

    public static SoundEvent CHARGE;
    public static SoundEvent BLAST;
    public static SoundEvent BEEP;
    public static SoundEvent HUM;

    private static SoundEvent register(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(OrbitalCannonMod.MOD_ID, name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {
        CHARGE = register("charge_whine");
        BLAST = register("strike_blast");
        BEEP = register("lock_beep");
        HUM = register("beam_hum");
    }
}
