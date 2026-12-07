package com.example.orbitalcannon.client;

/** Stage 1 reset: stripped-back void-orb visuals with a restrained black/white/cyan palette.
 * World-space additive geometry only; the optional portal shader supplies the true dark core. */
final class RealisticRift {
    private static final double TAU=2*Math.PI;
    private RealisticRift() {}
    private static double clamp(double x){return Math.max(0,Math.min(1,x));}
    private static double smooth(double x){x=clamp(x);return x*x*(3-2*x);}    
    private record C(float r,float g,float b) {}
    private static final C WHITE = new C(1f,.98f,.92f);
    private static final C CYAN = new C(.78f,.96f,1f);
    private static final C DIM = new C(.58f,.80f,.90f);

    static double opening(RiftVisuals.Frame f){return smooth((f.age()/f.charge()-1./6)/.44)*(1-smooth((f.age()-f.charge()+2)/4));}
    static double radius(RiftVisuals.Frame f){return f.unit()*(3.0+(StudioPreset.current().mainOrbRadius()-3.0)*opening(f));}

    /** Camera-facing proxy for the optional analytic ray shader. Camera is origin. */
    static boolean proxy(RiftVisuals.Sink v,RiftVisuals.Frame f,double x,double y,double z){
        double r=radius(f);
        // Half buried: the centre is at the target surface.
        double len=Math.sqrt(x*x+y*y+z*z);
        if(opening(f)<.002 || len<r*3.0)return false;
        double nx=x/len,ny=y/len,nz=z/len,rx=nz,rz=-nx,rl=Math.hypot(rx,rz);
        if(rl<1e-6){rx=1;rz=0;rl=1;} rx/=rl;rz/=rl;
        double ux=ny*rz,uy=nz*rx-nx*rz,uz=-ny*rx;
        double size=r*3.6;
        for(int i=0;i<4;i++){
            double a=(i==0||i==3)?-size:size,b=i<2?-size:size;
            v.vertex(x+rx*a+ux*b,y+uy*b,z+rz*a+uz*b,1,1,1,(float)opening(f));
        }
        return true;
    }

    static void mesh(RiftVisuals.Sink v,RiftVisuals.Frame f,double x,double y,double z,boolean portal){
        mesh(v,f,x,y,z,portal,true);
    }
    static void mesh(RiftVisuals.Sink v,RiftVisuals.Frame f,double x,double y,double z,boolean portal,boolean groundTrace){
        double t=f.age(),c=f.charge(),d=t-c,u=f.unit(),p=clamp(t/c),o=opening(f),r=radius(f);
        int n=Math.max(24,Math.min(96,f.sides()*2));

        if(d<0 && groundTrace){
            // Replace decorative glyphs with a faint flat target trace.
            double reticle = .06*smooth(p*5.0);
            if(reticle>.0001){
                disk(v,x,y+.08*u,z,18*u,22*u,n,8,CYAN,reticle,t*.02);
                disk(v,x,y+.08*u,z,35*u,38*u,n,8,DIM,reticle*.55,-t*.012);
            }
        }

        if(portal && o>.0001){
            // No additive portal shell here. The analytic shader now supplies the solid black orb directly.
        }

        // Same staggered formation schedule as the depth-aware GPU shader.
        if(t>=SecondaryOrbSequence.FIRST_ARRIVAL-SecondaryOrbSequence.DESCENT && d<2.2){
            double collapse=smooth((p-.86)/.12);
            double vanish=1-smooth((d+.02)/.30);
            StudioPreset preset=StudioPreset.current();
            double orbit=preset.secondaryOrbitRadius(preset.mainOrbRadius()*u,u);
            for(int i=0;i<SecondaryOrbSequence.COUNT;i++){
                double phase=i*TAU/SecondaryOrbSequence.COUNT;
                double arrival=SecondaryOrbSequence.arrival(i),since=t-arrival;
                if(since>=-SecondaryOrbSequence.DESCENT && since<SecondaryOrbSequence.FADE_END){
                    double landing=phase+SecondaryOrbSequence.spin(arrival,c,preset.maximumOrbitalSpeed());
                    double bx=x+orbit*Math.cos(landing),bz=z+orbit*Math.sin(landing);
                    double h=Math.max(160*u,f.height());
                    double low=y+h*(1-smooth((since+SecondaryOrbSequence.DESCENT)/SecondaryOrbSequence.DESCENT));
                    double alpha=1-smooth((since-2)/6);
                    if(low<y+h && alpha>.001)column(v,bx,bz,low,y+h,1.25*u,n,new C(1,1,1),alpha);
                }
                if(since<0)continue;
                double growth=smooth(since/4);
                double theta=phase+SecondaryOrbSequence.spin(t,c,preset.maximumOrbitalSpeed());
                double radial=mix(orbit,0,collapse);
                double visibility=growth*vanish;
                if(visibility<.002)continue;
                double sr=u*preset.secondaryOrbRadius()*growth*(1-.25*collapse);
                double altitude=y+preset.secondaryCenterHeight(sr);
                double ox=x+radial*Math.cos(theta),oz=z+radial*Math.sin(theta);
                fragmentRim(v,ox,altitude,oz,sr,n,visibility*preset.rimBrightness()/100,y);
            }
        }
        // Compatibility renderer: actual cylindrical geometry, never a billboard.
        // Skip the miniature aiming preview and keep the same impact envelope as GLSL.
        if(!groundTrace && d>=0 && d<28){
            double a=1-smooth((d-14)/14);
            column(v,x,z,y,y+1024*u,8*u,n,new C(1,1,1),a);
        }
    }

    private static void fragmentRim(RiftVisuals.Sink v,double x,double y,double z,double r,int n,double a,double ground){
        double len=Math.sqrt(x*x+y*y+z*z);if(len<.001||r<.001)return;
        double nx=x/len,ny=y/len,nz=z/len,rx=nz,rz=-nx,l=Math.hypot(rx,rz);
        if(l<1e-6){rx=1;rz=0;l=1;}rx/=l;rz/=l;
        double ux=ny*rz,uy=nz*rx-nx*rz,uz=-ny*rx;
        for(int i=0;i<n;i++)for(int band=0;band<2;band++){
            double inner=r*(band==0?.965:1.015),outer=r*(band==0?1.015:1.17);
            double ai=band==0?0:a*.8,ao=band==0?a*.8:0;
            RimVertex[] quad=new RimVertex[4];
            for(int j=0;j<4;j++){
                double angle=(i+(j>=2?1:0))*TAU/n,rad=(j==0||j==3)?inner:outer;
                double q=rad*Math.cos(angle),w=rad*Math.sin(angle);
                quad[j]=new RimVertex(x+rx*q+ux*w,y+uy*w,z+rz*q+uz*w,(j==0||j==3)?ai:ao);
            }
            clipRim(v,quad,ground);
        }
    }
    private record RimVertex(double x,double y,double z,double a){
        RimVertex atGround(RimVertex other,double ground){
            double t=(ground-y)/(other.y-y);
            return new RimVertex(mix(x,other.x,t),ground,mix(z,other.z,t),mix(a,other.a,t));
        }
        void emit(RiftVisuals.Sink v){pt(v,x,y,z,WHITE,a);}
    }
    /** Clip each fallback quad against the same plane as the analytic sphere.
     * The QUADS pipeline accepts triangulated pieces as degenerate quads. */
    private static void clipRim(RiftVisuals.Sink v,RimVertex[] quad,double ground){
        RimVertex[] clipped=new RimVertex[6];int count=0;
        RimVertex prev=quad[3];
        for(RimVertex next:quad){
            if((prev.y>=ground)!=(next.y>=ground))clipped[count++]=prev.atGround(next,ground);
            if(next.y>=ground)clipped[count++]=next;
            prev=next;
        }
        if(count==4){for(int i=0;i<4;i++)clipped[i].emit(v);return;}
        for(int i=1;i+1<count;i++){
            clipped[0].emit(v);clipped[i].emit(v);clipped[i+1].emit(v);clipped[i+1].emit(v);
        }
    }
    private static void column(RiftVisuals.Sink v,double x,double z,double low,double high,double r,int n,C c,double alpha){
        for(int i=0;i<n;i++){
            double a=i*TAU/n,b=(i+1)*TAU/n,ax=x+r*Math.cos(a),az=z+r*Math.sin(a),bx=x+r*Math.cos(b),bz=z+r*Math.sin(b);
            pt(v,ax,low,az,c,alpha);pt(v,bx,low,bz,c,alpha);pt(v,bx,high,bz,c,alpha);pt(v,ax,high,az,c,alpha);
            pt(v,x,low,z,c,alpha);pt(v,ax,low,az,c,alpha);pt(v,bx,low,bz,c,alpha);pt(v,x,low,z,c,alpha);
            pt(v,x,high,z,c,alpha);pt(v,bx,high,bz,c,alpha);pt(v,ax,high,az,c,alpha);pt(v,x,high,z,c,alpha);
        }
    }
    private static void disk(RiftVisuals.Sink v,double x,double y,double z,double inner,double outer,int n,int bands,C c,double alpha,double phase){
        for(int j=0;j<bands;j++){
            double t=j/(double)bands,q=(j+1)/(double)bands;
            double a=inner+(outer-inner)*t,b=inner+(outer-inner)*q;
            double aa=alpha*(1-t),bb=alpha*(1-q);
            for(int i=0;i<n;i++){
                double s=phase+i*TAU/n,w=phase+(i+1)*TAU/n;
                pt(v,x+a*Math.cos(s),y,z+a*Math.sin(s),c,aa);
                pt(v,x+b*Math.cos(s),y,z+b*Math.sin(s),c,bb);
                pt(v,x+b*Math.cos(w),y,z+b*Math.sin(w),c,bb);
                pt(v,x+a*Math.cos(w),y,z+a*Math.sin(w),c,aa);
            }
        }
    }
    private static void shell(RiftVisuals.Sink v,double x,double y,double z,double inner,double outer,int n,int bands,C c,double alpha,double phase){
        for(int j=0;j<bands;j++){
            double t=j/(double)bands,q=(j+1)/(double)bands;
            double p=-Math.PI/2+t*Math.PI,b=-Math.PI/2+q*Math.PI;
            double ra=mix(inner,outer,.5+.5*Math.sin(p+phase));
            double rb=mix(inner,outer,.5+.5*Math.sin(b+phase));
            double aa=alpha*Math.pow(Math.max(0,Math.sin(t*Math.PI)),1.6),bb=alpha*Math.pow(Math.max(0,Math.sin(q*Math.PI)),1.6);
            for(int i=0;i<n;i++){
                double s=i*TAU/n,w=(i+1)*TAU/n;
                shellPoint(v,x,y,z,ra,s,p,c,aa);shellPoint(v,x,y,z,ra,w,p,c,aa);shellPoint(v,x,y,z,rb,w,b,c,bb);shellPoint(v,x,y,z,rb,s,b,c,bb);
            }
        }
    }
    private static void shellPoint(RiftVisuals.Sink v,double x,double y,double z,double r,double a,double b,C c,double alpha){
        double cb=Math.cos(b);
        pt(v,x+r*cb*Math.cos(a),y+r*Math.sin(b),z+r*cb*Math.sin(a),c,alpha);
    }
    private static void haze(RiftVisuals.Sink v,double x,double y,double z,double r,int n,int bands,C c,double alpha,double phase){
        for(int j=0;j<bands;j++){
            double t=j/(double)bands,q=(j+1)/(double)bands;
            double p=-Math.PI/2+t*Math.PI,b=-Math.PI/2+q*Math.PI;
            double aa=alpha*(1-t)*(1-t),bb=alpha*(1-q)*(1-q);
            for(int i=0;i<n;i++){
                double s=phase+i*TAU/n,w=phase+(i+1)*TAU/n;
                double ra=r*(.92+.10*Math.sin(3*s+phase)+.05*Math.cos(5*p-phase));
                double rb=r*(.92+.10*Math.sin(3*w+phase)+.05*Math.cos(5*b-phase));
                shellPoint(v,x,y,z,ra,s,p,c,aa);shellPoint(v,x,y,z,ra,w,p,c,aa);shellPoint(v,x,y,z,rb,w,b,c,bb);shellPoint(v,x,y,z,rb,s,b,c,bb);
            }
        }
    }
    private static void sphere(RiftVisuals.Sink v,double x,double y,double z,double r,int n,int bands,C c,double a){
        for(int j=0;j<bands;j++){
            double p=-Math.PI/2+j*Math.PI/bands,q=-Math.PI/2+(j+1)*Math.PI/bands,rr=r*Math.cos(p),rs=r*Math.cos(q);
            for(int i=0;i<n;i++){
                double s=i*TAU/n,t=(i+1)*TAU/n;
                pt(v,x+rr*Math.cos(s),y+r*Math.sin(p),z+rr*Math.sin(s),c,a*.55);
                pt(v,x+rr*Math.cos(t),y+r*Math.sin(p),z+rr*Math.sin(t),c,a*.55);
                pt(v,x+rs*Math.cos(t),y+r*Math.sin(q),z+rs*Math.sin(t),c,a*.55);
                pt(v,x+rs*Math.cos(s),y+r*Math.sin(q),z+rs*Math.sin(s),c,a*.55);
            }
        }
    }
    private static void dome(RiftVisuals.Sink v,double x,double y,double z,double r,int n,int bands,C c,double a){
        for(int j=0;j<bands;j++){
            double t=j/(double)bands,q=(j+1)/(double)bands;
            double p=t*Math.PI/2,b=q*Math.PI/2;
            double aa=a*Math.pow(1-t,2.5),bb=a*Math.pow(1-q,2.5);
            for(int i=0;i<n;i++){
                double s=i*TAU/n,w=(i+1)*TAU/n;
                pt(v,x+r*Math.cos(p)*Math.cos(s),y+r*Math.sin(p)*.64,z+r*Math.cos(p)*Math.sin(s),c,aa);
                pt(v,x+r*Math.cos(p)*Math.cos(w),y+r*Math.sin(p)*.64,z+r*Math.cos(p)*Math.sin(w),c,aa);
                pt(v,x+r*Math.cos(b)*Math.cos(w),y+r*Math.sin(b)*.64,z+r*Math.cos(b)*Math.sin(w),c,bb);
                pt(v,x+r*Math.cos(b)*Math.cos(s),y+r*Math.sin(b)*.64,z+r*Math.cos(b)*Math.sin(s),c,bb);
            }
        }
    }
    private static void streak(RiftVisuals.Sink v,double x,double y,double z,double xx,double yy,double zz,double w,C c,double a){
        pt(v,x-w,y,z,c,a*.3);pt(v,x+w,y,z,c,a*.3);pt(v,xx+w*.25,yy,zz,c,a);pt(v,xx-w*.25,yy,zz,c,a);
        pt(v,x,y,z-w,c,a*.3);pt(v,x,y,z+w,c,a*.3);pt(v,xx,yy,zz+w*.25,c,a);pt(v,xx,yy,zz-w*.25,c,a);
    }
    private static void pt(RiftVisuals.Sink v,double x,double y,double z,C c,double a){v.vertex(x,y,z,c.r,c.g,c.b,(float)clamp(a));}
    private static double mix(double a,double b,double t){return a+(b-a)*t;}
}
