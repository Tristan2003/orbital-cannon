package com.example.orbitalcannon.client;

import com.example.orbitalcannon.CelestialBalance;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Deterministic optical centers match CelestialMesh's animated geometry. */
final class CelestialOptics {
    record Lens(double x,double y,double z,double radius,double strength){
        double distance(){return Math.sqrt(x*x+y*y+z*z);}
    }
    private CelestialOptics(){}
    private static double sat(double t){return Math.max(0,Math.min(1,t));}
    private static void add(List<Lens> out,double x,double y,double z,double r,double s){
        if(r>0&&s>.005)out.add(new Lens(x,y,z,r,sat(s)));
    }
    static void collect(List<Lens> out,int kind,double age,double x,double y,double z){
        switch(kind){
            case 0 -> {
                if(age<24){
                    double t=sat(age/24.);
                    add(out,x,y+.8,z,.35+.4*t,.45+.5*t);
                }else{
                    double d=age-24,f=sat(1-d/18.),front=50*(1-sat(d/2.));
                    // Finite beam field: successive compact optical regions along the active shaft.
                    for(double h=2;h<50;h+=5)if(h>=front)add(out,x,y+h,z,1.08,.48*f);
                    if(d>=2)add(out,x,y+.55,z,Math.max(.7*f+.24,CelestialBalance.blastRadius(d)*.30),.9*f);
                }
            }
            case 1 -> {
                double f=Math.min(sat(age/5.),sat((121-age)/8.));
                add(out,x,y+3.8,z,.9,.95*f);
            }
            case 2 -> {
                if(age<36){
                    double t=sat(age/36.),r=5.5*(1-t*t)+.3;
                    add(out,x,y+1,z,.45+.4*t,.65+.35*t);
                    for(int i=0;i<6;i++){
                        double p=i*Math.PI/3+age*.13+age*age*.0018;
                        add(out,x+Math.cos(p)*r,y+1.4+Math.sin(t*Math.PI)*2+.32*Math.sin(p*2)*(1-t),
                                z+Math.sin(p)*r,.27,.56*(1-.6*t));
                    }
                }else{
                    double t=sat((age-36)/24.);
                    add(out,x,y+.65,z,.7+3.8*t,.65*(1-t));
                }
            }
            case 3 -> {
                for(int i=0;i<6;i++){
                    double p=i*Math.PI/3+age*.10,r=2.4+.2*Math.sin(age*.07+i);
                    add(out,x+Math.cos(p)*r,y+2.1+.35*Math.sin(p*2),z+Math.sin(p)*r,.32,.72);
                }
            }
            default -> {} // No world warp on armour cosmetics.
        }
    }
    static List<Lens> bounded(List<Lens> all,int quality){
        int limit=switch(quality){case 1->12;case 2->24;case 3->40;default->56;};
        var next=new ArrayList<Lens>();
        for(Lens f:all)if(Double.isFinite(f.x()+f.y()+f.z()+f.radius()+f.strength())
                &&f.distance()>f.radius()*1.15&&f.distance()<144.
                &&CelestialPerformance.significant(f.distance(),f.radius()*3.4,f.strength(),quality))next.add(f);
        // Prefer largest apparent, strongest fields; avoid a server-spammed unbounded postprocess.
        next.sort(Comparator.comparingDouble((Lens l)->l.strength()*l.radius()/Math.max(1,l.distance())).reversed());
        if(next.size()>limit)next.subList(limit,next.size()).clear();
        // Draw far fields before near fields. Every lens samples the same immutable world snapshot.
        next.sort(Comparator.comparingDouble(Lens::distance).reversed());
        return List.copyOf(next);
    }
}
