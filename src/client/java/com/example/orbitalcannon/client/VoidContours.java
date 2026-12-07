package com.example.orbitalcannon.client;

/** Stage 3: luminous radial pressure bands mapped onto sampled block terrain.
 * Top faces follow the heightfield; vertical connectors highlight steps and ridges.
 * The only geometry is the illuminated surface, not floating rings or upright cylinders. */
final class VoidContours {
    private VoidContours(){}
    private static final int MAX_RINGS=12;
    static void mesh(RiftVisuals.Sink v,RiftVisuals.Frame f,double x,double y,double z,
                     double cameraY,ContourTerrain.Snapshot terrain){
        if(terrain==null)return; // Do not invent a flat surface for missing chunks.
        double t=f.age(),c=f.charge(),d=t-c,p=clamp(t/c);
        double envelope=smooth((p-.08)/.20)*(1-smooth((d-55)/70));
        if(envelope<=.0001)return;
        int levels=f.sides()>=40?9:f.sides()>=24?8:6;
        double[] radius=new double[MAX_RINGS],power=new double[MAX_RINGS],width=new double[MAX_RINGS];
        int count=0;double unit=f.unit(),step=terrain.step();
        // Broad, nearly monochrome contours progressively reveal the surrounding landscape.
        for(int i=0;i<levels;i++){
            double q=smooth((p-.12-i*.037)/.23);
            double fade=1-smooth((d-3-i*1.8)/45.);
            if(q*fade<.001)continue;
            radius[count]=unit*(12+10.3*i+3.5*smooth(p));
            power[count]=envelope*q*fade*(.90-.041*i);
            width[count]=Math.max(step*1.15,unit*(2.6+.14*i));count++;
        }
        // Separate impact fronts push outward across the changing terrain.
        for(int j=0;j<3;j++){
            double k=(d-j*9)/58.;if(k<0||k>=1)continue;
            radius[count]=unit*(5+(140-j*8)*(1-Math.pow(1-k,1.4)));
            power[count]=(.98-.14*j)*Math.pow(1-k,.75);
            width[count]=Math.max(step*1.35,unit*(3.1+2.3*k));count++;
        }
        if(count==0)return;
        // Restrict the mesh to the largest active contour, then evaluate four corners.
        double reach=0;for(int i=0;i<count;i++)reach=Math.max(reach,radius[i]+width[i]*2.25);
        int startX=Math.max(0,(int)Math.floor((terrain.centerX()-reach-terrain.minX())/step));
        int endX=Math.min(terrain.size()-1,(int)Math.floor((terrain.centerX()+reach-terrain.minX())/step));
        int startZ=Math.max(0,(int)Math.floor((terrain.centerZ()-reach-terrain.minZ())/step));
        int endZ=Math.min(terrain.size()-1,(int)Math.floor((terrain.centerZ()+reach-terrain.minZ())/step));
        // Reuse the previous row's radial samples. No allocation per vertex or cell.
        float[] row=new float[endX-startX+2],next=new float[row.length];
        for(int ix=startX;ix<=endX+1;ix++)row[ix-startX]=light(terrain.x(ix),terrain.z(startZ),radius,power,width,count,t);
        for(int iz=startZ;iz<=endZ;iz++){
            double z0=terrain.z(iz),z1=terrain.z(iz+1);
            for(int ix=startX;ix<=endX+1;ix++)next[ix-startX]=light(terrain.x(ix),z1,radius,power,width,count,t);
            for(int ix=startX;ix<=endX;ix++){
                int h=terrain.height(ix,iz);if(h==ContourTerrain.UNKNOWN)continue;
                int idx=ix-startX;float a=row[idx],b=row[idx+1],cc=next[idx+1],dd=next[idx];
                if(Math.max(Math.max(a,b),Math.max(cc,dd))<.006f)continue;
                double x0=terrain.x(ix),x1=terrain.x(ix+1),yy=h-cameraY+.035;
                vertex(v,x+x0,yy,z+z0,a);vertex(v,x+x1,yy,z+z0,b);
                vertex(v,x+x1,yy,z+z1,cc);vertex(v,x+x0,yy,z+z1,dd);
                // One connector per shared edge: no double-bright seams or tall light curtains.
                int right=terrain.height(ix+1,iz),back=terrain.height(ix,iz+1);
                if(right!=ContourTerrain.UNKNOWN&&right!=h&&Math.abs((long)right-h)<=12){
                    double other=right-cameraY+.035;
                    vertex(v,x+x1,yy,z+z0,b*.60f);vertex(v,x+x1,other,z+z0,b*.60f);
                    vertex(v,x+x1,other,z+z1,cc*.60f);vertex(v,x+x1,yy,z+z1,cc*.60f);
                }
                if(back!=ContourTerrain.UNKNOWN&&back!=h&&Math.abs((long)back-h)<=12){
                    double other=back-cameraY+.035;
                    vertex(v,x+x0,yy,z+z1,dd*.60f);vertex(v,x+x1,yy,z+z1,cc*.60f);
                    vertex(v,x+x1,other,z+z1,cc*.60f);vertex(v,x+x0,other,z+z1,dd*.60f);
                }
            }
            float[] swap=row;row=next;next=swap;
        }
    }
    private static float light(double x,double z,double[] radius,double[] power,double[] width,int count,double time){
        double r=Math.hypot(x,z);if(r>158)return 0;
        double angle=Math.atan2(z,x);
        // Small coherent deformations make the contour resemble pressure moving through matter.
        double offset=.65*Math.sin(angle*3+r*.045-time*.025)+.38*Math.sin(angle*7-r*.065+time*.018);
        double value=0;
        for(int i=0;i<count;i++){
            double q=Math.abs(r+offset-radius[i])/width[i];if(q>2.25)continue;
            double core=1-smooth(q/.62),halo=(1-smooth(q/2.25))*.36;
            value=Math.max(value,power[i]*(core*.78+halo));
        }
        return (float)clamp(value);
    }
    private static void vertex(RiftVisuals.Sink v,double x,double y,double z,float a){
        // Broad pale green-cyan halo; bright cores approach white without saturated neon.
        float heat=(float)smooth(a/.7);v.vertex(x,y,z,.64f+.36f*heat,.88f+.12f*heat,.90f+.10f*heat,a);
    }
    private static double clamp(double a){return Math.max(0,Math.min(1,a));}
    private static double smooth(double a){a=clamp(a);return a*a*(3-2*a);}
}
