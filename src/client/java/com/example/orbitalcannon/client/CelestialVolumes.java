package com.example.orbitalcannon.client;

import com.example.orbitalcannon.CelestialBalance;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Pure timeline-to-volume mapping; gameplay and packets stay unchanged. */
final class CelestialVolumes {
    static final int BEAM=0, ORB=1, SHELL=2;
    record Field(int kind,double x,double y,double z,double size,double strength){
        double distance(){return Math.sqrt(x*x+y*y+z*z);}
        double bound(){return kind==BEAM?size+2:kind==ORB?size*4.5:size+1.5;}
    }
    private CelestialVolumes(){}
    private static double sat(double t){return Math.max(0,Math.min(1,t));}
    private static void add(List<Field> out,int kind,double x,double y,double z,double size,double f){
        if(size>.02&&size<=25&&f>.005)out.add(new Field(kind,x,y,z,size,sat(f)));
    }
    static void collect(List<Field> out,int kind,double age,double x,double y,double z){
        switch(kind){
            case 0 -> {
                if(age<24){double t=sat(age/24.);add(out,ORB,x,y+.8,z,.35+.4*t,.45+.5*t);}
                else{
                    double d=age-24,f=sat(1-d/18.),front=50*(1-sat(d/2.));
                    add(out,BEAM,x,y+(50+front)*.5,z,(50-front)*.5,f);
                    if(d>=2)add(out,SHELL,x,y+.20,z,CelestialBalance.blastRadius(d),f);
                }
            }
            case 1 -> {
                double f=Math.min(sat(age/5.),sat((121-age)/8.));
                add(out,ORB,x,y+3.8,z,.9,f);
            }
            case 2 -> {
                if(age<36){
                    double t=sat(age/36.),r=5.5*(1-t*t)+.3;
                    add(out,ORB,x,y+1,z,.45+.4*t,.9);
                    for(int i=0;i<6;i++){
                        double p=i*Math.PI/3+age*.13+age*age*.0018;
                        add(out,ORB,x+Math.cos(p)*r,y+1.4+Math.sin(t*Math.PI)*2+.32*Math.sin(p*2)*(1-t),
                            z+Math.sin(p)*r,.27,.65);
                    }
                }else{
                    double t=sat((age-36+1)/24.);
                    add(out,SHELL,x,y+.22,z,18*t,(1-t)*.9+.05);
                }
            }
            case 3 -> {
                for(int i=0;i<6;i++){
                    double p=i*Math.PI/3+age*.10,r=2.4+.2*Math.sin(age*.07+i);
                    add(out,ORB,x+Math.cos(p)*r,y+2.1+.35*Math.sin(p*2),z+Math.sin(p)*r,.32,.7);
                }
            }
            default -> {}
        }
    }
    static List<Field> bounded(List<Field> all,int quality){
        int max=switch(quality){case 1->8;case 2->16;case 3->24;default->32;};
        var next=new ArrayList<Field>();
        for(Field f:all)if(Double.isFinite(f.x()+f.y()+f.z()+f.size()+f.strength())&&f.distance()-f.bound()<144
                &&CelestialPerformance.significant(f.distance(),f.bound(),f.strength(),quality))next.add(f);
        next.sort(Comparator.comparingDouble((Field f)->f.strength()*f.bound()/Math.max(1,f.distance())).reversed());
        if(next.size()>max)next.subList(max,next.size()).clear();
        return List.copyOf(next);
    }
}
