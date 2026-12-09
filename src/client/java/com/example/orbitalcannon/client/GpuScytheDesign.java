package com.example.orbitalcannon.client;
/** Parametric centerline scaffold; all actual cross-section widths are GPU-expanded.
 * Pure math, independent of Minecraft; positive X is blade-facing. */
final class GpuScytheDesign {
    static final int[][] PIECES={
        {0,40,10,0}, {1,80,16,0}, {4,32,10,0}, {6,48,8,0},
        {2,32,10,0}, {2,32,10,1}, {2,32,10,2}, {3,20,8,0},
        {5,16,6,0}, {5,16,6,1}, {5,16,6,2}, {5,16,6,3}
    };
    static final double PI=Math.PI;
    // Special item coordinates are unit-space, with grip near (.5,.5,.5).
    static final float PIVOT_X=.80f,PIVOT_Y=.70f,PIVOT_Z=.50f;
    static final float MIN_X=-1.10f,MAX_X=1.66f,MIN_Y=-1.10f,MAX_Y=1.72f,MIN_Z=-.33f,MAX_Z=.33f;
    static double bladeWidth(double t){
        double u=Math.max(0,Math.min(1,(t-.90)/.10));
        return (1.02-.82*t+.16*Math.sin(PI*t))*(1-u*u*(3-2*u));
    }
    static int vertexCount(){int n=0;for(var p:PIECES)n+=4*p[1]*p[2];return n;}
    record Sample(float x,float y,float z,float dx,float dy,float dz){}
    static Sample sample(int kind,double t,double v,double phase,int index){
        double a=v*2*PI,c=Math.cos(a),s=Math.sin(a);
        double x,y,z=0,dx,dy,dz;
        switch(kind){
            case 0 -> { // octagonal forged grip, pommel and steel spine
                x=-.30;y=-.99+1.73*t;dx=.065*c;dy=0;dz=.065*s;
            }
            case 1,6 -> {
                // A low, swept crescent rather than a deep C-shaped blade.
                // Both the metal and the luminous cutting edge share this exact curve.
                x=-.29+1.30*t-.12*Math.pow(t,5);
                y=.70+.33*Math.sin(PI*t)-.20*t-.13*Math.pow(t,6);
                double tx=1.30-.60*Math.pow(t,4),ty=.33*PI*Math.cos(PI*t)-.20-.78*Math.pow(t,5);
                double len=Math.hypot(tx,ty),nx=-ty/len,ny=tx/len;
                if(kind==1){
                    // Thin forged diamond-section blade: a single continuous edge.
                    dx=.19*nx*c;dy=.19*ny*c;dz=.032*Math.copySign(1.-Math.abs(c),s);
                }else{
                    // Match shader's static blade width exactly; rail sits on the cutting edge.
                    double width=bladeWidth(t);
                    x-=nx*.19*width;y-=ny*.19*width;
                    dx=.021*nx*c;dy=.021*ny*c;dz=.018*s;
                }
            }
            case 2 -> { // counter-rotating tilted collars with visible moving lobes
                double q=t*2*PI+(index%2==0?1:-1)*phase*2*PI;
                double tilt=index==1?-.32:.25, ct=Math.cos(tilt),st=Math.sin(tilt);
                double radius=index==2?.157:.123;
                double yy=index==0?-.75:index==1?.015:.69;
                x=-.30+radius*Math.cos(q);y=yy+radius*Math.sin(q)*st;z=radius*Math.sin(q)*ct;
                dx=.033*Math.cos(q)*c;
                dy=.033*(Math.sin(q)*st*c+ct*s);
                dz=.033*(Math.sin(q)*ct*c-st*s);
            }
            case 3 -> { // faceted central gem, diamond cross section
                x=-.30;y=.54+.36*t;dx=.132*c;dy=0;dz=.132*s;
            }
            case 4 -> { // backward counter-hook, separate from forward crescent
                x=-.31-.42*t;y=.71+.29*Math.sin(PI*t)+.06*t;
                double tx=-.42,ty=.29*PI*Math.cos(PI*t)+.06,len=Math.hypot(tx,ty);
                dx=-.12*ty/len*c;dy=.12*tx/len*c;dz=.026*Math.copySign(1.-Math.abs(c),s);
            }
            case 5 -> { // four curved cage ribs around the core
                double q=index*PI*.5+.16*Math.sin(PI*t);
                double rr=.063+.13*Math.sin(PI*t);
                x=-.30+rr*Math.cos(q);y=.54+.39*t;z=rr*Math.sin(q);
                dx=.019*c*Math.cos(q)-.019*s*Math.sin(q);
                dy=0;dz=.019*c*Math.sin(q)+.019*s*Math.cos(q);
            }
            default -> throw new IllegalArgumentException("scythe part "+kind);
        }
        return new Sample((float)x,(float)y,(float)z,(float)dx,(float)dy,(float)dz);
    }
}
