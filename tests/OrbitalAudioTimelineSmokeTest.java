package com.example.orbitalcannon;
public final class OrbitalAudioTimelineSmokeTest {
    public static void main(String[] args){
        for(int i=0;i<OrbitalAudioTimeline.ORBS;i++){
            int t=OrbitalAudioTimeline.arrival(i);
            if(t!=80+i*20||t-8<0||t>=240)throw new AssertionError("formation");
            if(!Double.isFinite(OrbitalAudioTimeline.landingAngle(i,240,9)))throw new AssertionError("position");
        }
        int[] pulses=OrbitalAudioTimeline.PULSES;
        for(int i=2;i<pulses.length;i++)
            if(pulses[i]-pulses[i-1]>=pulses[i-1]-pulses[i-2])throw new AssertionError("pulse rate");
        if(pulses[pulses.length-1]>=240)throw new AssertionError("pulse after impact");
        if(StrikeTimeline.IMPACT-StrikeTimeline.FORMATION!=80)throw new AssertionError("hold length");
        for(int t=StrikeTimeline.FORMATION;t<StrikeTimeline.IMPACT;t++){
            if(!StrikeTimeline.silent(t,StrikeTimeline.IMPACT)||StrikeTimeline.visibility(t,StrikeTimeline.IMPACT)!=0)throw new AssertionError("silent hold");
        }
        if(StrikeTimeline.visualAge(StrikeTimeline.IMPACT,StrikeTimeline.IMPACT)!=240||StrikeTimeline.silent(StrikeTimeline.IMPACT,StrikeTimeline.IMPACT))throw new AssertionError("release clock");
        System.out.println("PASS timed descending cues, accelerating pulse and pre-impact timing");
    }
}
