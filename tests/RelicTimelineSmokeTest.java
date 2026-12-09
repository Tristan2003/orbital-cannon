package com.example.orbitalcannon;
public final class RelicTimelineSmokeTest {
    public static void main(String[] args){
        for(int k=0;k<4;k++)for(int age=0;age<=RelicTimeline.duration(k);age++){
            int p=RelicTimeline.pose(k,age,3.9,false);
            if(p<16||p>23)throw new AssertionError("frame range");
            double progress=RelicTimeline.progress(k,age,3.9);
            if(progress<0||progress>1)throw new AssertionError("progress");
        }
        if(RelicTimeline.visualAge(0,23,500)>=24||RelicTimeline.visualAge(2,35,500)>=36)throw new AssertionError("premature release");
        if(RelicTimeline.pose(0,24,0,true)!=23)throw new AssertionError("finish");
        if(RelicTimeline.visualAge(3,100,500)!=104)throw new AssertionError("bounded prediction");
        if(RelicTimeline.inspection(0)!=1||RelicTimeline.inspection(31.9)!=8||RelicTimeline.inspection(32)!=0)throw new AssertionError("inspect");
        if(RelicTimeline.recoil(0)!=9||RelicTimeline.recoil(5.9)!=12||RelicTimeline.recoil(6)!=0)throw new AssertionError("recoil");
        if(RelicTimeline.retract(23,0)!=23||RelicTimeline.retract(23,11.9)!=16||RelicTimeline.retract(23,12)!=-1)throw new AssertionError("retract");
        System.out.println("PASS timeline bounds, authoritative phase transitions, inspection, recoil and retraction");
    }
}
