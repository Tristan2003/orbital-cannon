package com.example.orbitalcannon;

public final class ImpactZoneSmokeTest {
    public static void main(String[] args){
        if(!ImpactZone.lethal(0,0)||!ImpactZone.lethal(30,0)||!ImpactZone.lethal(-30,0)
                ||!ImpactZone.lethal(18,24)||!ImpactZone.lethal(-18,-24))
            throw new AssertionError("inside or on kill boundary");
        if(ImpactZone.lethal(30.001,0)||ImpactZone.lethal(25,25)||ImpactZone.lethal(0,-31))
            throw new AssertionError("outside circular kill column");
        if(ImpactZone.EFFECT_RADIUS!=200)throw new AssertionError("effect radius");
        System.out.println("PASS horizontal circular kill boundary and 200-block effect radius");
    }
}
