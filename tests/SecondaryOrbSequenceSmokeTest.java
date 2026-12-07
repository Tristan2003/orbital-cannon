package com.example.orbitalcannon.client;
public final class SecondaryOrbSequenceSmokeTest {
    public static void main(String[] args){
        double previous=-1;
        for(int i=0;i<SecondaryOrbSequence.COUNT;i++){
            double arrival=SecondaryOrbSequence.arrival(i);
            if(arrival!=80+i*20||(i>0&&arrival-previous!=20))throw new AssertionError("spacing");
            if(i>0&&arrival-SecondaryOrbSequence.DESCENT<=previous+SecondaryOrbSequence.FADE_END)
                throw new AssertionError("overlapping shafts");
            previous=arrival;
        }
        if(previous!=180||previous+4>=240*.86)throw new AssertionError("collapse starts before formation");
        double first=SecondaryOrbSequence.spin(80.001,240,9);
        if(!(first>0))throw new AssertionError("spin");
        double eps=.0001;
        double initial=(SecondaryOrbSequence.spin(80+eps,240,9)-SecondaryOrbSequence.spin(80,240,9))/eps;
        double peak=(SecondaryOrbSequence.spin(235.2+eps,240,9)-SecondaryOrbSequence.spin(235.2,240,9))/eps;
        if(Math.abs(peak/initial-9)>.001)throw new AssertionError("speed");
        System.out.println("PASS six arrivals, 20 tick spacing, no beam overlap, formation before collapse, 9x acceleration");
    }
}
