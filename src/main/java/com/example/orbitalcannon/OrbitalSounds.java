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
    public static SoundEvent SPEAR_IMPACT, HALO_PULSE, HALO_DEFLECT, HALO_CLOSE, CHOIR_RELEASE, CHERUB_BOLT, CHERUB_FINAL, RIFT_LOCK, RIFT_COMMIT, RIFT_CANCEL, RELIC_REJECT;
    public static SoundEvent BLADE_SLASH, BOW_FIRE, BOW_HIT, SCYTHE_SWEEP, AEGIS_OPEN, AEGIS_BLOCK, AEGIS_CLOSE;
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
        BLADE_SLASH=spatial("blade_slash",24);
        BOW_FIRE=spatial("bow_fire",24);
        BOW_HIT=spatial("bow_hit",40);
        SCYTHE_SWEEP=spatial("scythe_sweep",40);
        AEGIS_OPEN=spatial("aegis_open",24);
        AEGIS_BLOCK=spatial("aegis_block",24);
        AEGIS_CLOSE=spatial("aegis_close",24);
        CHARGE = spatial("charge_whine",512);
        BLAST = spatial("strike_blast",768);
        BEEP = register("lock_beep");
        RELIC_SPEAR=register("relic_spear");
        SPEAR_IMPACT=spatial("spear_impact",64);
        RELIC_HALO=register("relic_halo");
        HALO_PULSE=spatial("halo_pulse",40);
        HALO_DEFLECT=spatial("halo_deflect",24);
        HALO_CLOSE=spatial("halo_close",32);
        RELIC_CHOIR=register("relic_choir");
        CHOIR_RELEASE=spatial("choir_release",64);
        RELIC_CHERUB=register("relic_cherub");
        CHERUB_BOLT=spatial("cherub_bolt",24);
        CHERUB_FINAL=spatial("cherub_final",48);
        RIFT_LOCK=register("rift_lock");
        RIFT_COMMIT=spatial("rift_commit",24);
        RIFT_CANCEL=register("rift_cancel");
        RELIC_REJECT=register("relic_reject");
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
