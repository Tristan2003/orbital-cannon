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
    public static SoundEvent RELIC_SPEAR, RELIC_HALO, RELIC_CHOIR, RELIC_CHERUB;
    public static SoundEvent GRAVITY_BED, SHAFT_FALL, SHAFT_CONTACT, ORB_SNAP, HEART_PULSE, IMPLOSION_PULL, DISCHARGE_CRACK, DISCHARGE_THUNDER, AFTERMATH;

    private static SoundEvent register(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(OrbitalCannonMod.MOD_ID, name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    private static SoundEvent spatial(String name,float range){
        Identifier id=Identifier.fromNamespaceAndPath(OrbitalCannonMod.MOD_ID,name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT,id,SoundEvent.createFixedRangeEvent(id,range));
    }
    public static void init() {
        CHARGE = spatial("charge_whine",512);
        BLAST = spatial("strike_blast",768);
        BEEP = register("lock_beep");
        RELIC_SPEAR=register("relic_spear");
        RELIC_HALO=register("relic_halo");
        RELIC_CHOIR=register("relic_choir");
        RELIC_CHERUB=register("relic_cherub");
        HUM = spatial("beam_hum",384);
        GRAVITY_BED = spatial("gravity_bed",512);
        SHAFT_FALL = spatial("shaft_fall",384);
        SHAFT_CONTACT = spatial("shaft_contact",384);
        ORB_SNAP = spatial("orb_snap",384);
        HEART_PULSE = spatial("heart_pulse",384);
        IMPLOSION_PULL = spatial("implosion_pull",512);
        DISCHARGE_CRACK = spatial("discharge_crack",768);
        DISCHARGE_THUNDER = spatial("discharge_thunder",768);
        AFTERMATH = spatial("aftermath",512);
    }
}
