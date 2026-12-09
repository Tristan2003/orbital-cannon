package com.example.orbitalcannon;
public final class CelestialBalanceSmokeTest{
    public static void main(String[] args){
        if(CelestialBalance.blastDamage(0)!=48||CelestialBalance.blastDamage(6)!=20||
            CelestialBalance.blastDamage(6.01)!=0)throw new AssertionError("blast endpoints");
        for(double d=0;d<6;d+=.05){
            if(CelestialBalance.blastDamage(d)<CelestialBalance.blastDamage(d+.05)||
                CelestialBalance.blastPush(d)<CelestialBalance.blastPush(d+.05))throw new AssertionError("falloff");
        }
        if(CelestialBalance.blastRadius(9)!=6||CelestialBalance.blastRadius(18)!=6)throw new AssertionError("visual radius");
        if(CelestialBalance.CHOIR_DAMAGE!=36||CelestialBalance.CHOIR_PUSH<=2.5||CelestialBalance.CHOIR_LIFT<.9)
            throw new AssertionError("choir power");
        if(CelestialBalance.HALO_DAMAGE!=8||CelestialBalance.HALO_PULSE_INTERVAL!=20||
            CelestialBalance.CHERUB_BOLT_DAMAGE!=12||CelestialBalance.CHERUB_FINAL_DAMAGE!=36)
            throw new AssertionError("relic balance");
        System.out.println("PASS radial damage falloff, knockback, pulse cadence and visual radius");
    }
}
