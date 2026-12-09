package com.example.orbitalcannon;
/** Pure presentation timeline; never changes cast timing. */
public final class RelicTimeline {
    private RelicTimeline(){}
    public static int duration(int kind){return switch(kind){case 0->24;case 1->120;case 2->60;case 3->240;default->0;};}
    public static int charge(int kind){return kind==0?24:kind==2?36:0;}
    public static boolean charging(int kind,int age){return charge(kind)>0&&age<charge(kind);}
    public static double visualAge(int kind,int age,double elapsed){
        double a=Math.min(duration(kind),Math.max(0,age)+Math.max(0,Math.min(4,elapsed)));
        return charging(kind,age)?Math.min(a,charge(kind)-.001):a;
    }
    public static int pose(int kind,int age,double elapsed,boolean finished){
        if(finished)return 23;
        double a=visualAge(kind,age,elapsed);
        if(charging(kind,age))return 16+Math.min(7,(int)(8*a/charge(kind)));
        // Active rings settle to the deployed pose. Immediate casts deploy over eight ticks.
        return 16+Math.min(7,(int)Math.max(0,a));
    }
    /** Eight baked inspection poses over 1.6 seconds. */
    public static int inspection(double ticks){
        if(ticks<0||ticks>=32)return 0;
        return 1+Math.min(7,(int)(ticks/4));
    }
    /** Four recoil poses, no camera movement. */
    public static int recoil(double ticks){
        if(ticks<0||ticks>=6)return 0;
        return 9+Math.min(3,(int)(ticks/1.5));
    }
    /** Reverse deployed geometry after the recoil hold; returns -1 for idle. */
    public static int retract(int startPose,double ticks){
        if(ticks<0||ticks>=12)return -1;
        if(ticks<4)return startPose;
        int step=(int)(ticks-4);
        return Math.max(16,startPose-step);
    }
    public static double progress(int kind,int age,double elapsed){
        int d=charging(kind,age)?charge(kind):duration(kind)-charge(kind);
        if(d<=0)return 1;
        double a=visualAge(kind,age,elapsed)-(charging(kind,age)?0:charge(kind));
        return Math.max(0,Math.min(1,a/d));
    }
}
