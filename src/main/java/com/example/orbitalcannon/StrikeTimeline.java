package com.example.orbitalcannon;
/** 12s formation, 4s blackout, then impact. */
public final class StrikeTimeline {
    public static final int FORMATION=240, SUSPENSE=80, IMPACT=FORMATION+SUSPENSE, FADE_TO_BLACK=8;
    public static boolean extended(double charge){return charge==IMPACT;}
    public static double formation(double charge){return extended(charge)?FORMATION:charge;}
    public static boolean silent(double age,double charge){return extended(charge)&&age>=FORMATION&&age<charge;}
    public static double visualAge(double age,double charge){
        if(!extended(charge))return age;
        return age<FORMATION?age:age<charge?FORMATION:age-SUSPENSE;
    }
    public static double visibility(double age,double charge){
        if(!extended(charge)||age>=charge)return 1;
        double x=Math.max(0,Math.min(1,(FORMATION-age)/FADE_TO_BLACK));
        return x*x*(3-2*x);
    }
    private StrikeTimeline(){}
}
