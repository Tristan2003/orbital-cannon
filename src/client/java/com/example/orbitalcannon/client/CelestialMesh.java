package com.example.orbitalcannon.client;

import com.example.orbitalcannon.CelestialBalance;

/** Pure deterministic quad geometry. GPU rasterizes alpha silhouettes and additive radiance. */
final class CelestialMesh {
    @FunctionalInterface interface Sink {void vertex(double x,double y,double z,float r,float g,float b,float a);}
    private static final double TAU=Math.PI*2;
    private static final int WHITE=0xf0ffff,CYAN=0x37dfff,VIOLET=0x8172ff,BLACK=0x02020a;
    private CelestialMesh(){}
    private static double clamp(double t){return Math.max(0,Math.min(1,t));}
    private static void v(Sink s,double x,double y,double z,int color,double a){
        s.vertex(x,y,z,((color>>16)&255)/255f,((color>>8)&255)/255f,(color&255)/255f,(float)clamp(a));
    }
    private static int seg(int n){return Math.max(12,Math.min(48,n));}
    static void mesh(Sink s,int kind,double age,double x,double y,double z,int quality){
        int n=seg(quality);double a=age*.12;
        switch(kind){
            case 0 -> {
                if(age<24){
                    double t=clamp(age/24.);
                    ring(s,x,y+.12,z,3-2.2*t,.06,.18,0,a,n,WHITE,.9);
                    ring(s,x,y+3.4-2*t,z,1.5-.6*t,.08,.26,.65,-a,n,CYAN,.75);
                    orb(s,x,y+.8,z,.35+.4*t,a,n,.85);
                }else{
                    double d=age-24,fade=clamp(1-d/18.);
                    double height=50,front=height*(1-clamp(d/2.));
                    double width=.26+.32*Math.exp(-d*.35);
                    column(s,x,y+front,z,height-front,width,n,WHITE,fade);
                    column(s,x,y+front,z,height-front,width*2.8,n,CYAN,fade*.20);
                    column(s,x,y+front,z,height-front,width*4.8,n,VIOLET,fade*.09);
                    column(s,x,y+front,z,height-front,width*7.2,n,CYAN,fade*.025);
                    if(d>=2){
                        double blast=CelestialBalance.blastRadius(d);
                        double flash=Math.exp(-(d-2)*.42);
                        ring(s,x,y+.22,z,blast,.12,.85,0,a,n,CYAN,fade);
                        ring(s,x,y+.5,z,blast*.84,.09,.55,.25,-a,n,WHITE,fade);
                        ring(s,x,y+.12,z,blast*.65,.06,.45,0,-a*1.6,n,VIOLET,fade*.7);
                        // Short local flash without global exposure or vanilla particles.
                        sphere(s,x,y+.45,z,.45+1.4*flash,Math.min(n,20),WHITE,flash*.32);
                        orb(s,x,y+.55,z,.7*fade+.08,a,n,fade);
                    }
                    for(int j=0;j<2;j++)helix(s,x,y+front,z,height-front,width*2.2,a+j*Math.PI,fade,n);
                }
            }
            case 1 -> {
                double f=Math.min(clamp(age/5.),clamp((121-age)/8.));
                ring(s,x,y+.17,z,9,.06,.42,0,a,n,WHITE,f*.9);
                ring(s,x,y+2.3,z,8.5+.25*Math.sin(a),.07,.38,.12,-a,n,CYAN,f);
                ring(s,x,y+4,z,7.5,.07,.48,.32,a,n,WHITE,f*.85);
                ring(s,x,y+3.8,z,3.5,.06,.40,.90,-a*1.4,n,VIOLET,f);
                orb(s,x,y+3.8,z,.9,a,n,f);
            }
            case 2 -> {
                if(age<36){
                    double t=clamp(age/36.),r=5.5*(1-t*t)+.3;
                    ring(s,x,y+.15,z,5.5*(1-.7*t),.08,.3,0,a,n,CYAN,.9);
                    for(int i=0;i<6;i++){
                        double p=i*Math.PI/3+age*.13+age*age*.0018;
                        double nx=x+Math.cos(p)*r,ny=y+1.4+Math.sin(t*Math.PI)*2+.32*Math.sin(p*2)*(1-t),nz=z+Math.sin(p)*r;
                        orb(s,nx,ny,nz,.27,a+i,Math.min(n,16),.85);
                        beam(s,nx,ny,nz,x,y+1,z,.04,CYAN,.65);
                    }
                    orb(s,x,y+1,z,.45+.4*t,a,n,.95);
                }else{
                    double t=clamp((age-36+1)/24.),r=18*t,f=1-.7*t;
                    ring(s,x,y+.22,z,r,.12,.8,0,a,n,WHITE,f);
                    ring(s,x,y+.65,z,Math.max(.1,r-.45),.09,.65,0,-a,n,CYAN,f);
                    ring(s,x,y+.9,z,Math.max(.1,r*.88),.08,.5,.12,a,n,VIOLET,f);
                }
            }
            case 3 -> {
                for(int i=0;i<6;i++){
                    double p=i*Math.PI/3+age*.10,r=2.4+.2*Math.sin(age*.07+i);
                    orb(s,x+Math.cos(p)*r,y+2.1+.35*Math.sin(p*2),z+Math.sin(p)*r,.32,a+i,Math.min(n,16),.9);
                }
                ring(s,x,y+2.1,z,2.4,.025,.12,.12,a,n,CYAN,.35);
            }
            default -> {}
        }
    }
    static void shadow(Sink s,int kind,double age,double x,double y,double z,int n){
        if(kind==0&&age<24)sphere(s,x,y+.8,z,.28+.32*clamp(age/24.),n,BLACK,.94);
        if(kind==1)sphere(s,x,y+3.8,z,.72,n,BLACK,.95*Math.min(clamp(age/5.),clamp((121-age)/8.)));
        if(kind==2&&age<36){
            double t=clamp(age/36.),r=5.5*(1-t*t)+.3;
            sphere(s,x,y+1,z,.36+.31*t,n,BLACK,.95);
            for(int i=0;i<6;i++){
                double p=i*Math.PI/3+age*.13+age*age*.0018;
                sphere(s,x+Math.cos(p)*r,y+1.4+Math.sin(t*Math.PI)*2+.32*Math.sin(p*2)*(1-t),z+Math.sin(p)*r,.20,12,BLACK,.94);
            }
        }
        if(kind==3)for(int i=0;i<6;i++){
            double p=i*Math.PI/3+age*.10,r=2.4+.2*Math.sin(age*.07+i);
            sphere(s,x+Math.cos(p)*r,y+2.1+.35*Math.sin(p*2),z+Math.sin(p)*r,.25,12,BLACK,.96);
        }
    }
    static void bolt(Sink s,double ax,double ay,double az,double bx,double by,double bz,double age){
        double f=clamp(1-age/7.);
        beam(s,ax,ay,az,bx,by,bz,.055,WHITE,f);
        beam(s,ax,ay,az,bx,by,bz,.19,CYAN,.32*f);
        orb(s,bx,by,bz,.15+.32*clamp(age/7.),age*.3,12,f);
    }
    /**
     * One continuous convex hexagonal ward in local player space.
     * Positive depth faces away from the player. Only additive quads;
     * low-opacity center avoids obscuring first-person aim.
     */
    static void aegis(Sink s,double opening,double strength,double flash){
        double f=clamp(opening),hp=clamp(strength),hit=clamp(flash);
        if(f<=0)return;
        double scale=.72+.28*f,energy=(.45+.55*hp)*f;
        for(int i=0;i<18;i++){
            double a=i/3.,b=(i+1)/3.;
            // Surface: subdivided annulus and center with soft transparency.
            wardBand(s,a,b,0,.50,scale,CYAN,.020*energy,.055*energy+.08*hit);
            wardBand(s,a,b,.50,.94,scale,VIOLET,.055*energy+.08*hit,.09*energy+.12*hit);
            // Machined luminous frame, plus an outer violet falloff.
            wardBand(s,a,b,.94,.985,scale,CYAN,.09*energy,.75*energy);
            wardBand(s,a,b,.985,1.015,scale,WHITE,.78*energy+.2*hit,.78*energy+.2*hit);
            wardBand(s,a,b,1.015,1.12,scale,VIOLET,.27*energy+.15*hit,0);
        }
        for(int i=0;i<6;i++){
            // Inner containment ring and six edge-to-center seams, no detached bolts.
            wardBand(s,i,i+1,.48,.50,scale,CYAN,.26*energy,.20*energy);
            wardPoint(s,i,.50,scale,CYAN,.12*energy);
            wardPoint(s,i+.035,.50,scale,CYAN,.12*energy);
            wardPoint(s,i+.018,.94,scale,CYAN,.32*energy);
            wardPoint(s,i-.018,.94,scale,CYAN,.32*energy);
        }
    }
    private static void wardBand(Sink s,double a,double b,double r,double R,double scale,int color,double inner,double outer){
        wardPoint(s,a,r,scale,color,inner);wardPoint(s,a,R,scale,color,outer);
        wardPoint(s,b,R,scale,color,outer);wardPoint(s,b,r,scale,color,inner);
    }
    private static void wardPoint(Sink s,double sector,double radius,double scale,int color,double alpha){
        double i=Math.floor(sector),t=sector-i,a=Math.PI/6+i*TAU/6,b=a+TAU/6;
        double x=(Math.cos(a)*(1-t)+Math.cos(b)*t)*radius*.98*scale;
        double y=(Math.sin(a)*(1-t)+Math.sin(b)*t)*radius*1.13*scale;
        double depth=(.16*(1-radius*radius))*scale;
        v(s,x,y,depth,color,alpha);
    }
    /** Local-space divine effects. +Z points along the attack. */
    static void divine(Sink s,int kind,double age,int detail){
        if(age<0)return;
        int n=Math.max(12,Math.min(36,detail));
        if(kind==0||kind==1){
            double life=kind==0?9:14,t=clamp(age/life);
            if(t>=1)return;
            double fade=Math.pow(1-t,.8),radius=kind==0?1.1+3.3*(1-Math.pow(1-t,2)):2.1+5.8*(1-Math.pow(1-t,2));
            double arc=kind==0?Math.toRadians(40):Math.toRadians(55);
            for(int i=0;i<n;i++){
                double u=i/(double)n,w=(i+1)/(double)n;
                if(kind==0){
                    crescent(s,kind,u,w,radius,arc,.50,CYAN,fade*.16);
                    crescent(s,kind,u,w,radius,arc,.18,WHITE,fade*.85);
                    crescent(s,kind,u,w,radius-.28,arc,.10,VIOLET,fade*.44);
                }else{
                    // Broad feathered wake plus two thin, high-contrast cutting edges.
                    crescent(s,kind,u,w,radius-.13,arc,.88,VIOLET,fade*.24);
                    crescent(s,kind,u,w,radius-.30,arc,.38,VIOLET,fade*.55);
                    crescent(s,kind,u,w,radius,arc,.22,CYAN,fade*.78);
                    crescent(s,kind,u,w,radius+.02,arc,.075,WHITE,fade*.98);
                    crescent(s,kind,u,w,radius-.52,arc,.095,VIOLET,fade*.60);
                }
            }
        }else if(kind==2){
            // A single luminous head with a continuous tapered accretion wake.
            double phase=age*.5;
            ring(s,0,0,0,.21,.045,.22,Math.PI/2,phase,n,WHITE,.95);
            ring(s,0,0,0,.34,.035,.18,.8,-phase,n,VIOLET,.76);
            sphere(s,0,0,0,.24,12,CYAN,.16);
            for(int i=0;i<n;i++){
                double a=TAU*i/n,b=TAU*(i+1)/n;
                v(s,.15*Math.cos(a),.15*Math.sin(a),.12,WHITE,.82);
                v(s,.15*Math.cos(b),.15*Math.sin(b),.12,WHITE,.82);
                v(s,.035*Math.cos(b+phase),.035*Math.sin(b+phase),-1.5,VIOLET,0);
                v(s,.035*Math.cos(a+phase),.035*Math.sin(a+phase),-1.5,VIOLET,0);
            }
        }else if(kind==3){
            double t=clamp(age/11.),f=1-t;
            if(f<=0)return;
            double r=.18+1.55*(1-Math.pow(1-t,2));
            ring(s,0,0,0,r,.045,.28,.8,age*.16,n,WHITE,f*.8);
            ring(s,0,0,0,r*.8,.07,.22,1.25,-age*.18,n,VIOLET,f*.65);
            sphere(s,0,0,0,.15+.5*t,12,CYAN,f*.18);
        }
    }
    static void divineShadow(Sink s,int kind,double age){
        if(kind==2)sphere(s,0,0,0,.135,12,BLACK,.95);
        if(kind==3&&age<4)sphere(s,0,0,0,.15*(1-age/4),12,BLACK,.75*(1-age/4));
    }
    private static void crescent(Sink s,int kind,double a,double b,double radius,double arc,double width,int color,double fade){
        slashPoint(s,kind,a,radius,arc,-width,color,0);
        slashPoint(s,kind,a,radius,arc,0,color,fade);
        slashPoint(s,kind,b,radius,arc,0,color,fade);
        slashPoint(s,kind,b,radius,arc,-width,color,0);
        slashPoint(s,kind,a,radius,arc,0,color,fade);
        slashPoint(s,kind,a,radius,arc,width,color,0);
        slashPoint(s,kind,b,radius,arc,width,color,0);
        slashPoint(s,kind,b,radius,arc,0,color,fade);
    }
    private static void slashPoint(Sink s,int kind,double t,double radius,double arc,double edge,int color,double alpha){
        double a=(2*t-1)*arc,taper=Math.pow(Math.max(0,Math.sin(Math.PI*t)),.65);
        double r=Math.max(.05,radius+edge*taper),x=Math.sin(a)*r,z=Math.cos(a)*r;
        double y=kind==0?x*.56-.20+edge*.20:Math.sin(Math.PI*t)*.46+x*.12+edge*.83;
        v(s,x,y,z,color,alpha*taper);
    }
    private static void orb(Sink s,double x,double y,double z,double r,double a,int n,double f){
        ring(s,x,y,z,r,.035,.16,.4,a,n,WHITE,f);
        ring(s,x,y,z,r*1.32,.035,.18,1.15,-a,n,CYAN,f*.75);
        ring(s,x,y,z,r*1.7,.035,.20,.18,a*.7,n,VIOLET,f*.35);
        // Broad luminous annulus with radially fading edges, like an accretion disk.
        ring(s,x,y,z,r*1.35,r*.12,r*.42,.40,a,n,CYAN,f*.36);
        ring(s,x,y,z,r*1.65,r*.06,r*.30,.40,a,n,VIOLET,f*.24);
    }
    private static void ring(Sink s,double x,double y,double z,double r,double w,double halo,double tilt,double phase,int n,int col,double f){
        for(int i=0;i<n;i++){
            double a=TAU*i/n,b=TAU*(i+1)/n,pulse=.65+.35*Math.pow(Math.sin(a*2+phase),2);
            band(s,x,y,z,Math.max(.01,r-w),r+w,a,b,tilt,phase,col,f*pulse,f*pulse);
            band(s,x,y,z,r+w,r+w+halo,a,b,tilt,phase,col,f*.36*pulse,0);
            band(s,x,y,z,Math.max(.005,r-w-halo),Math.max(.01,r-w),a,b,tilt,phase,col,0,f*.36*pulse);
        }
    }
    private static void band(Sink s,double x,double y,double z,double r,double R,double a,double b,double tilt,double phase,int col,double f,double g){
        pt(s,x,y,z,r,a,tilt,phase,col,f);pt(s,x,y,z,R,a,tilt,phase,col,g);
        pt(s,x,y,z,R,b,tilt,phase,col,g);pt(s,x,y,z,r,b,tilt,phase,col,f);
    }
    private static void pt(Sink s,double x,double y,double z,double r,double a,double tilt,double phase,int col,double f){
        double u=r*Math.cos(a),w=r*Math.sin(a)*Math.cos(tilt);
        v(s,x+u*Math.cos(phase)-w*Math.sin(phase),y+r*Math.sin(a)*Math.sin(tilt),z+u*Math.sin(phase)+w*Math.cos(phase),col,f);
    }
    private static void column(Sink s,double x,double y,double z,double h,double r,int n,int col,double f){
        if(h<=.001)return;
        for(int i=0;i<n;i++){
            double a=TAU*i/n,b=TAU*(i+1)/n;
            v(s,x+r*Math.cos(a),y,z+r*Math.sin(a),col,f);v(s,x+r*Math.cos(b),y,z+r*Math.sin(b),col,f);
            v(s,x+r*Math.cos(b),y+h,z+r*Math.sin(b),col,f*.85);v(s,x+r*Math.cos(a),y+h,z+r*Math.sin(a),col,f*.85);
        }
    }
    private static void helix(Sink s,double x,double y,double z,double h,double r,double a,double f,int n){
        if(h<=.001)return;
        int steps=Math.min(48,Math.max(24,n*2));
        for(int i=0;i<steps;i++){
            double p=a+i*TAU*4/steps,q=a+(i+1)*TAU*4/steps;
            beam(s,x+r*Math.cos(p),y+h*i/steps,z+r*Math.sin(p),x+r*Math.cos(q),y+h*(i+1)/steps,z+r*Math.sin(q),.055,CYAN,f*.75);
        }
    }
    // Crossed ribbons give a world-space luminous line from multiple viewpoints.
    private static void beam(Sink s,double ax,double ay,double az,double bx,double by,double bz,double w,int col,double f){
        double dx=bx-ax,dy=by-ay,dz=bz-az,len=Math.sqrt(dx*dx+dy*dy+dz*dz);
        if(len<1e-6)return;
        double h=Math.hypot(dx,dz),ux=h>1e-6?-dz/h:1,uz=h>1e-6?dx/h:0;
        double vx=dy*uz/len,vy=(dz*ux-dx*uz)/len,vz=-dy*ux/len;
        ribbon(s,ax,ay,az,bx,by,bz,ux*w,0,uz*w,col,f);
        ribbon(s,ax,ay,az,bx,by,bz,vx*w,vy*w,vz*w,col,f);
    }
    private static void ribbon(Sink s,double ax,double ay,double az,double bx,double by,double bz,double x,double y,double z,int c,double f){
        v(s,ax+x,ay+y,az+z,c,f);v(s,ax-x,ay-y,az-z,c,f);v(s,bx-x,by-y,bz-z,c,f);v(s,bx+x,by+y,bz+z,c,f);
    }
    private static void sphere(Sink s,double x,double y,double z,double r,int n,int col,double f){
        int steps=Math.min(24,seg(n));
        int bands=steps<=12?6:8;
        for(int j=0;j<bands;j++)for(int i=0;i<steps;i++){
            double a=TAU*i/steps,b=TAU*(i+1)/steps,p=-Math.PI/2+Math.PI*j/bands,q=p+Math.PI/bands;
            sp(s,x,y,z,r,a,p,col,f);sp(s,x,y,z,r,b,p,col,f);sp(s,x,y,z,r,b,q,col,f);sp(s,x,y,z,r,a,q,col,f);
        }
    }
    private static void sp(Sink s,double x,double y,double z,double r,double a,double p,int c,double f){
        v(s,x+r*Math.cos(a)*Math.cos(p),y+r*Math.sin(p),z+r*Math.sin(a)*Math.cos(p),c,f);
    }
}
