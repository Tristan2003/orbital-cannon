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
    public static double progress(int kind,int age,double elapsed){
        int d=charging(kind,age)?charge(kind):duration(kind)-charge(kind);
        if(d<=0)return 1;
        double a=visualAge(kind,age,elapsed)-(charging(kind,age)?0:charge(kind));
        return Math.max(0,Math.min(1,a/d));
    }
}
