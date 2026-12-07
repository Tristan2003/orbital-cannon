package com.example.orbitalcannon.client;

/** Additional world-space emissive geometry for the late eclipse composite only.
 * Pure math: no Minecraft state, shader changes, camera overrides or GPU resource ownership. */
final class EclipseSpectacle {
    private static final double TAU = Math.PI * 2;
    private static final Color GOLD = new Color(1f,.47f,.075f), WHITE = new Color(1f,.94f,.78f),
            VIOLET = new Color(.36f,.055f,1f), CRIMSON = new Color(1f,.035f,.20f),
            PINK = new Color(.9f,.10f,.60f);
    private record Color(float r,float g,float b) {}
    private record P(double x,double y,double z) {}
    private EclipseSpectacle() {}

    static void mesh(RiftVisuals.Sink sink,RiftVisuals.Frame f,double x,double y,double z) {
        double age=f.age(), charge=f.charge(), d=age-charge, p=clamp(age/charge), u=f.unit();
        double opening=smooth((p-1.0/6)/.44)*(1-smooth(d/55));
        int n=f.sides(), segments=Math.max(24,n*2);
        double cy=y+f.height(), spin=age*.017;
        if(opening>0.0001) {
            double r=u*(.5+38.5*opening);
            // The inner corona stays narrow and white; outer glow falls away continuously.
            // Two tilted, warped bands give the aperture depth when viewed edge-on.
            halo(sink,x,cy,z,r*.94,r*1.045,r*1.23,0,spin,0,segments,WHITE,GOLD,.60*opening);
            halo(sink,x,cy,z,r*1.04,r*1.23,r*1.72,.18,spin*.55,.12,segments,GOLD,VIOLET,.30*opening);
            halo(sink,x,cy,z,r*1.11,r*1.44,r*2.10,-.28,-spin*.72,.20,segments,PINK,VIOLET,.16*opening);
            // Magnetic-looking streamers bend around the opening, with bright tapered roots.
            int arms=n>=40?12:n>=24?8:5, steps=n>=40?20:12;
            for(int j=0;j<arms;j++) {
                double offset=j*TAU/arms+spin;
                for(int k=0;k<steps;k++) {
                    double t=k/(double)steps,q=(k+1)/(double)steps;
                    P a=point(x,cy,z,r*(1.02+1.2*t),offset+2.1*t,.16*Math.sin(offset),r*.16*Math.sin(t*Math.PI));
                    P b=point(x,cy,z,r*(1.02+1.2*q),offset+2.1*q,.16*Math.sin(offset),r*.16*Math.sin(q*Math.PI));
                    double aa=.54*opening*Math.pow(1-t,1.7),bb=.54*opening*Math.pow(1-q,1.7);
                    strip(sink,a,b,r*(.030*(1-t)+.004),r*(.030*(1-q)+.004),j%3==0?GOLD:VIOLET,aa,bb);
                }
            }
            // Deterministic debris tracks spiral inwards; no random flicker between frames.
            int fragments=n>=40?48:n>=24?28:14;
            for(int j=0;j<fragments;j++) {
                double t=fract(age*.008*(1+(j%4)*.17)+j*.61803398875);
                double trail=Math.min(1,t+.065);
                double angle=j*2.399963+spin*.85-t*2.8;
                double radius=r*(2.30-1.22*t);
                P head=point(x,cy,z,radius,angle,.28*Math.sin(j*1.3),r*.24*Math.sin(j*1.6+t*3));
                P tail=point(x,cy,z,r*(2.30-1.22*trail),angle-.065*2.8,.28*Math.sin(j*1.3),r*.24*Math.sin(j*1.6+trail*3));
                double a=.70*opening*Math.sin(Math.PI*t);
                strip(sink,head,tail,u*.32,u*.045,j%4==0?WHITE:j%2==0?GOLD:VIOLET,a,0);
            }
        }
        // A spatial wake only during the crossing: a finite streak behind the falling seed.
        if(p>=215.0/240 && d<0) {
            double k=smooth((p-215.0/240)/(25.0/240));
            double headY=y+Math.max(2*u,f.height()*(1-k));
            double length=Math.min(cy-headY, u*(16+44*k));
            double radius=u*(4+3*(1-k));
            if(length>.001) for(int j=0;j<6;j++) {
                for(int i=0;i<18;i++) {
                    double t=i/18.,q=(i+1)/18.;
                    double a=j*TAU/6+age*.10+t*4,b=j*TAU/6+age*.10+q*4;
                    P h=new P(x+radius*(1+t)*Math.cos(a),headY+length*t,z+radius*(1+t)*Math.sin(a));
                    P tail=new P(x+radius*(1+q)*Math.cos(b),headY+length*q,z+radius*(1+q)*Math.sin(b));
                    strip(sink,h,tail,u*(.65*(1-t)+.08),u*(.65*(1-q)+.08),j%2==0?WHITE:CRIMSON,.72*(1-t),.72*(1-q));
                }
            }
        }
        if(d>=0) {
            // A curved pressure front, not a screen-space flash. Thin bright equator and
            // soft gradients above and below it expand together, then dissolve.
            for(int wave=0;wave<2;wave++) {
                double k=(d-wave*13)/(64.+wave*18);
                if(k<0||k>=1)continue;
                double r=u*(3+(150+35*wave)*(1-Math.pow(1-k,1.7)));
                double a=.66*Math.pow(1-k,1.8),baseY=y+u*(1+wave*1.5);
                pressure(sink,x,baseY,z,r,segments,6,wave==0?GOLD:VIOLET,a);
                halo(sink,x,baseY,z,r*.91,r,r*1.09,0,0,0,segments,WHITE,wave==0?GOLD:VIOLET,a*.74);
            }
            // Short, localized luminous column of fragments at impact, no persistent beam.
            if(d<38) {
                double k=d/38, a=.64*Math.pow(1-k,1.5);
                for(int j=0;j<(n>=40?36:18);j++) {
                    double theta=j*2.399963, r=u*(4+47*k)*(.35+.65*Math.abs(Math.sin(j*8.31)));
                    double height=u*(3+62*Math.sin(k*Math.PI))*(.25+.75*Math.abs(Math.cos(j*3.71)));
                    P head=new P(x+r*Math.cos(theta),y+height,z+r*Math.sin(theta));
                    P tail=new P(x+r*.82*Math.cos(theta),y+height*.76,z+r*.82*Math.sin(theta));
                    strip(sink,head,tail,u*.43,u*.04,j%4==0?WHITE:GOLD,a,0);
                }
            }
        }
    }

    private static void halo(RiftVisuals.Sink v,double x,double y,double z,double inner,double peak,double outer,
                             double tilt,double phase,double warp,int n,Color core,Color edge,double alpha) {
        for(int i=0;i<n;i++) {
            double a=i*TAU/n,b=(i+1)*TAU/n;
            double wa=peak*warp*Math.sin(3*a+phase),wb=peak*warp*Math.sin(3*b+phase);
            double va=.70+.30*Math.sin(a*5+phase),vb=.70+.30*Math.sin(b*5+phase);
            P ia=point(x,y,z,inner,a,tilt,wa),ib=point(x,y,z,inner,b,tilt,wb);
            P pa=point(x,y,z,peak,a,tilt,wa),pb=point(x,y,z,peak,b,tilt,wb);
            P oa=point(x,y,z,outer,a,tilt,wa),ob=point(x,y,z,outer,b,tilt,wb);
            vertex(v,ia,edge,0);vertex(v,pa,core,alpha*va);vertex(v,pb,core,alpha*vb);vertex(v,ib,edge,0);
            vertex(v,pa,core,alpha*va);vertex(v,oa,edge,0);vertex(v,ob,edge,0);vertex(v,pb,core,alpha*vb);
        }
    }
    private static P point(double x,double y,double z,double radius,double angle,double tilt,double lift) {
        double s=radius*Math.sin(angle);
        return new P(x+radius*Math.cos(angle),y+s*Math.sin(tilt)+lift,z+s*Math.cos(tilt));
    }
    private static void pressure(RiftVisuals.Sink v,double x,double y,double z,double r,int n,int bands,Color c,double a) {
        for(int j=0;j<bands;j++) {
            double t=j/(double)bands,q=(j+1)/(double)bands;
            double p=t*Math.PI/2,b=q*Math.PI/2;
            // Make the pressure dome strongest at its rim and nearly transparent at its crown.
            double aa=a*.50*Math.pow(1-t,3),bb=a*.50*Math.pow(1-q,3);
            for(int i=0;i<n;i++) {
                double s=i*TAU/n,w=(i+1)*TAU/n;
                vertex(v,new P(x+r*Math.cos(p)*Math.cos(s),y+r*Math.sin(p)*.64,z+r*Math.cos(p)*Math.sin(s)),c,aa);
                vertex(v,new P(x+r*Math.cos(p)*Math.cos(w),y+r*Math.sin(p)*.64,z+r*Math.cos(p)*Math.sin(w)),c,aa);
                vertex(v,new P(x+r*Math.cos(b)*Math.cos(w),y+r*Math.sin(b)*.64,z+r*Math.cos(b)*Math.sin(w)),c,bb);
                vertex(v,new P(x+r*Math.cos(b)*Math.cos(s),y+r*Math.sin(b)*.64,z+r*Math.cos(b)*Math.sin(s)),c,bb);
            }
        }
    }
    /** Two crossed tapered ribbons avoid view-dependent disappearance. */
    private static void strip(RiftVisuals.Sink v,P a,P b,double wa,double wb,Color c,double aa,double ab) {
        double dx=b.x-a.x,dz=b.z-a.z,dy=b.y-a.y;
        double l=Math.hypot(dx,dz),full=Math.hypot(l,dy);
        if(full<1e-8)return;
        double nx=l>1e-8?-dz/l:1,nz=l>1e-8?dx/l:0;
        double mx=dy*nz/full,my=-l/full,mz=-dy*nx/full;
        // Vertical fallback for a purely vertical segment: first ribbon is X, second Z.
        if(l<1e-8){mx=0;my=0;mz=1;}
        ribbon(v,a,b,wa,wb,nx,0,nz,c,aa,ab);
        ribbon(v,a,b,wa,wb,mx,my,mz,c,aa*.72,ab*.72);
    }
    private static void ribbon(RiftVisuals.Sink v,P a,P b,double wa,double wb,double nx,double ny,double nz,Color c,double aa,double ab) {
        vertex(v,new P(a.x-wa*nx,a.y-wa*ny,a.z-wa*nz),c,aa);
        vertex(v,new P(a.x+wa*nx,a.y+wa*ny,a.z+wa*nz),c,aa);
        vertex(v,new P(b.x+wb*nx,b.y+wb*ny,b.z+wb*nz),c,ab);
        vertex(v,new P(b.x-wb*nx,b.y-wb*ny,b.z-wb*nz),c,ab);
    }
    private static void vertex(RiftVisuals.Sink v,P p,Color c,double a){v.vertex(p.x,p.y,p.z,c.r,c.g,c.b,(float)clamp(a));}
    private static double fract(double a){return a-Math.floor(a);}
    private static double clamp(double a){return Math.max(0,Math.min(1,a));}
    private static double smooth(double a){a=clamp(a);return a*a*(3-2*a);}
}
