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
        System.out.println("PASS timeline bounds and authoritative phase transitions");
    }
}
