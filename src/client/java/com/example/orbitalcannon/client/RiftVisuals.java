package com.example.orbitalcannon.client;

import com.example.orbitalcannon.StrikeTimeline;

/** Event Horizon meshes: an annular sky aperture, spiral accretion streams and collapse.
 * No Minecraft APIs or resource ownership. All geometry is emitted as additive quads. */
final class RiftVisuals {
    private static final double TAU=2*Math.PI;
    record Frame(double age,double charge,double height,double unit,int sides,double mainRadius){
        Frame(double age,double charge,double height,double unit,int sides){this(age,charge,height,unit,sides,30);}
    }
    static Frame visualFrame(Frame f){
        return new Frame(StrikeTimeline.visualAge(f.age(),f.charge()),StrikeTimeline.formation(f.charge()),f.height(),f.unit(),f.sides(),f.mainRadius());
    }
    @FunctionalInterface interface Sink {void vertex(double x,double y,double z,float r,float g,float b,float a);}
    private record C(float r,float g,float b){}
    private static final C GOLD=new C(1,.51f,.10f), IVORY=new C(1,.92f,.78f), VIOLET=new C(.42f,.07f,1), RED=new C(1,.06f,.25f), MAGENTA=new C(.86f,.12f,.70f);
    private RiftVisuals(){}
    static String phase(double age,double charge){
        if(StrikeTimeline.silent(age,charge))return "SILENT HORIZON";
        age=StrikeTimeline.visualAge(age,charge);charge=StrikeTimeline.formation(charge);
        double p=age/charge,d=age-charge;
        return p<1.0/6?"SEALING":p<.60?"RIFT OPENING":p<215.0/240?"EVENT HORIZON":d<0?"SINGULARITY CROSSING":d<60?"COLLAPSE":"AFTERMATH";
    }
    static void mesh(Sink v,Frame f,double x,double y,double z){
        double t=f.age(),c=f.charge(),d=t-c,u=f.unit(),h=f.height(),p=clamp(t/c),py=y+h;
        int n=f.sides();
        // Geometric seal: a fixed octagonal perimeter, counter-rotating arcs and cardinal glyphs.
        if(d<0){
            double a=.25+.55*smooth(p*5),r=u*(52-15*smooth(p));
            ring(v,x,y+.12*u,z,r,.6*u,8,Math.PI/8,GOLD,a,false);
            ring(v,x,y+.15*u,z,r*.86,.35*u,n,t*.012,VIOLET,a*.65,true);
            for(int i=0;i<8;i++){
                double ang=i*TAU/8;
                arc(v,x,y+.18*u,z,r*1.05,r*1.19,ang-.018,ang+.018,IVORY,a);
            }
        }
        double open=smooth((p-1.0/6)/.44)*(1-smooth(d/55.0));
        if(open>.0001){
            double r=u*(.5+38.5*open),spin=t*.023;
            // Several asymmetric annuli surround a hollow centre. A separate server display
            // supplies the dark starfield disk; additive meshes never pretend to darken the sky.
            ring(v,x,py,z,r,.8*u,n,spin,IVORY,.83*open,false);
            ring(v,x,py+.2*u,z,r*1.05,2.7*u,n,-spin,GOLD,.55*open,false);
            ring(v,x,py+.4*u,z,r*1.17,4.8*u,n,spin,VIOLET,.34*open,false);
            ring(v,x,py-.25*u,z,r*1.35,1.5*u,n,-spin*.7,RED,.39*open,true);
            // Swirling asymmetric ribbons in the plane of the tear. Variable width and fade.
            int arms=n>=24?6:3,steps=n>=40?32:20;
            for(int j=0;j<arms;j++)for(int i=0;i<steps;i++){
                double k=i/(double)steps,l=(i+1)/(double)steps;
                double a=j*TAU/arms+spin+k*TAU*.95,b=j*TAU/arms+spin+l*TAU*.95;
                double ra=r*(1.02+k*.95),rb=r*(1.02+l*.95);
                double w=u*(1.7*(1-k)+.15),ww=u*(1.7*(1-l)+.15);
                ribbon(v,x,py+u*Math.sin(a)*.55,z,ra,rb,w,ww,a,b,j%2==0?MAGENTA:GOLD,.62*open*(1-k));
            }
            // Suspended fragments orbit the perimeter, then vanish with the breach.
            for(int i=0;i<(n>=40?32:16);i++){
                double a=i*2.399963+t*(.013+(i%3)*.004),rr=r*(1.17+.32*Math.sin(i*5.8));
                double yy=py+u*(1.5+3*Math.sin(t*.035+i));
                double xx=x+rr*Math.cos(a),zz=z+rr*Math.sin(a);
                streak(v,xx,yy,zz,xx+u*Math.cos(a+.7),yy+u*1.8,zz+u*Math.sin(a+.7),u*.18,i%3==0?IVORY:VIOLET,.56*open);
            }
            // Curved tendrils reach from the edge of the portal towards the seal.
            if(p>.60&&d<0){
                double q=smooth((p-.60)/.20),strength=q*.5;
                for(int j=0;j<4;j++)for(int i=0;i<18;i++){
                    double k=i/18.,l=(i+1)/18.,a=j*TAU/4+spin+k*3,b=j*TAU/4+spin+l*3;
                    double rr=r*(.92*Math.pow(1-k,1.4)+.04),rr2=r*(.92*Math.pow(1-l,1.4)+.04);
                    streak(v,x+rr*Math.cos(a),py-h*k,z+rr*Math.sin(a),x+rr2*Math.cos(b),py-h*l,z+rr2*Math.sin(b),.17*u,VIOLET,strength*(.4+.6*Math.sin(Math.PI*k)));
                }
            }
        }
        if(p>=215.0/240&&d<0){
            double k=smooth((p-215.0/240)/(25.0/240));
            double yy=y+Math.max(2*u,h*(1-k)),r=u*(8-5*k);
            sphere(v,x,yy,z,r,n,5,IVORY,.68);
            sphere(v,x,yy,z,r*1.6,n,5,MAGENTA,.30);
            ring(v,x,yy,z,r*2.3,.6*u,n,t*.07,GOLD,.68,true);
            for(int j=0;j<3;j++){
                double a=j*TAU/3+t*.12;
                streak(v,x+r*Math.cos(a),yy,z+r*Math.sin(a),x+r*1.7*Math.cos(a+.8),Math.min(py,yy+u*10),z+r*1.7*Math.sin(a+.8),.32*u,RED,.65);
            }
        }
        if(d>=0){
            if(d<16){double k=d/16; sphere(v,x,y+2*u,z,u*(3+25*smooth(k)),n,6,IVORY,.85*Math.pow(1-k,2));}
            if(d<55){double k=d/55; sphere(v,x,y+2*u,z,u*(6+60*smooth(k)),n,6,MAGENTA,.45*(1-k));}
            for(int j=0;j<3;j++){
                double k=(d-j*7)/(53.+j*12); if(k<0||k>=1)continue;
                double r=u*(2+(145+j*30)*(1-Math.pow(1-k,1.6))),a=Math.pow(1-k,1.5);
                ring(v,x,y+u*(.7+j*.3),z,r,u*(.6+2*k),n,t*.01,j==0?IVORY:GOLD,.85*a,false);
                ring(v,x,y+u*(.8+j*.3),z,r*.97,3*u,n,-t*.015,j==0?RED:VIOLET,.33*a,true);
                if(j==0&&n>=24)sphere(v,x,y,z,r*.68,n,5,VIOLET,.09*a);
            }
            if(d<42){double k=d/42;for(int i=0;i<(n>=40?48:20);i++){
                double a=i*2.399963,rr=u*(3+80*k)*(.55+.45*Math.abs(Math.sin(i*4.23))),yy=y+u*(2+35*Math.sin(k*Math.PI)*Math.abs(Math.cos(i*3.21)));
                streak(v,x+rr*.77*Math.cos(a),yy-u*2,z+rr*.77*Math.sin(a),x+rr*Math.cos(a),yy,z+rr*Math.sin(a),u*.2,i%3==0?GOLD:RED,.75*(1-k));
            }}
            if(d<160){double a=.40*(1-d/160);ring(v,x,y+.2*u,z,64*u,1.1*u,n,t*.015,MAGENTA,a,true);}
        }
    }
    private static void ring(Sink v,double x,double y,double z,double r,double w,int n,double phase,C c,double a,boolean dash){for(int i=0;i<n;i++){if(dash&&i%4>=2)continue;arc(v,x,y,z,Math.max(0,r-w*.5),r+w*.5,phase+i*TAU/n,phase+(i+1)*TAU/n,c,a);}}
    private static void arc(Sink v,double x,double y,double z,double r,double rr,double a,double b,C c,double alpha){
        pt(v,x+r*Math.cos(a),y,z+r*Math.sin(a),c,alpha);pt(v,x+rr*Math.cos(a),y,z+rr*Math.sin(a),c,alpha*.3);pt(v,x+rr*Math.cos(b),y,z+rr*Math.sin(b),c,alpha*.3);pt(v,x+r*Math.cos(b),y,z+r*Math.sin(b),c,alpha);
    }
    private static void ribbon(Sink v,double x,double y,double z,double r,double rr,double w,double ww,double a,double b,C c,double alpha){
        pt(v,x+r*Math.cos(a),y,z+r*Math.sin(a),c,alpha);pt(v,x+(r+w)*Math.cos(a),y,z+(r+w)*Math.sin(a),c,0);pt(v,x+(rr+ww)*Math.cos(b),y,z+(rr+ww)*Math.sin(b),c,0);pt(v,x+rr*Math.cos(b),y,z+rr*Math.sin(b),c,alpha);
    }
    private static void sphere(Sink v,double x,double y,double z,double r,int n,int bands,C c,double a){for(int j=0;j<bands;j++){
        double p=-Math.PI/2+j*Math.PI/bands,q=-Math.PI/2+(j+1)*Math.PI/bands,rr=r*Math.cos(p),rs=r*Math.cos(q);
        for(int i=0;i<n;i++){double s=i*TAU/n,t=(i+1)*TAU/n;pt(v,x+rr*Math.cos(s),y+r*Math.sin(p),z+rr*Math.sin(s),c,a*.55);pt(v,x+rr*Math.cos(t),y+r*Math.sin(p),z+rr*Math.sin(t),c,a*.55);pt(v,x+rs*Math.cos(t),y+r*Math.sin(q),z+rs*Math.sin(t),c,a*.55);pt(v,x+rs*Math.cos(s),y+r*Math.sin(q),z+rs*Math.sin(s),c,a*.55);}
    }}
    private static void streak(Sink v,double x,double y,double z,double xx,double yy,double zz,double w,C c,double a){
        pt(v,x-w,y,z,c,a*.3);pt(v,x+w,y,z,c,a*.3);pt(v,xx+w*.25,yy,zz,c,a);pt(v,xx-w*.25,yy,zz,c,a);
        pt(v,x,y,z-w,c,a*.3);pt(v,x,y,z+w,c,a*.3);pt(v,xx,yy,zz+w*.25,c,a);pt(v,xx,yy,zz-w*.25,c,a);
    }
    private static void pt(Sink v,double x,double y,double z,C c,double a){v.vertex(x,y,z,c.r,c.g,c.b,(float)clamp(a));}
    private static double clamp(double k){return Math.max(0,Math.min(1,k));}private static double smooth(double k){k=clamp(k);return k*k*(3-2*k);}
}
