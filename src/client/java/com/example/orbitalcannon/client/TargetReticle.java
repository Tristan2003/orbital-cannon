package com.example.orbitalcannon.client;

/** World-space pale-green ring, centre diamond and cardinal sight lines. */
final class TargetReticle {
    static void mesh(RiftVisuals.Sink v,double x,double y,double z,double age,boolean locked){
        double radius=6.5, pulse=.86+.14*Math.sin(age*.20),alpha=(locked?.95:.68)*pulse;
        for(int i=0;i<80;i++){
            double a=i*Math.PI/40,b=(i+1)*Math.PI/40;
            band(v,x,y,z,radius-.095,radius+.095,a,b,alpha);
            band(v,x,y+.012,z,radius-.28,radius+.28,a,b,alpha*.17);
        }
        for(int i=0;i<4;i++){
            double a=i*Math.PI/2;
            line(v,x,y,z,Math.cos(a)*(radius-.05),Math.sin(a)*(radius-.05),
                    Math.cos(a)*(radius+3.1),Math.sin(a)*(radius+3.1),.11,alpha);
            double b=a+Math.PI/4,c=b+Math.PI/2;
            line(v,x,y+.018,z,1.20*Math.cos(b),1.20*Math.sin(b),1.20*Math.cos(c),1.20*Math.sin(c),.09,alpha);
        }
    }
    private static void band(RiftVisuals.Sink v,double x,double y,double z,double r,double rr,double a,double b,double k){
        pt(v,x+r*Math.cos(a),y,z+r*Math.sin(a),k);pt(v,x+rr*Math.cos(a),y,z+rr*Math.sin(a),k);
        pt(v,x+rr*Math.cos(b),y,z+rr*Math.sin(b),k);pt(v,x+r*Math.cos(b),y,z+r*Math.sin(b),k);
    }
    private static void line(RiftVisuals.Sink v,double x,double y,double z,double ax,double az,double bx,double bz,double w,double k){
        double n=Math.hypot(bx-ax,bz-az),dx=-(bz-az)*w/n,dz=(bx-ax)*w/n;
        pt(v,x+ax+dx,y,z+az+dz,k);pt(v,x+ax-dx,y,z+az-dz,k);
        pt(v,x+bx-dx,y,z+bz-dz,k);pt(v,x+bx+dx,y,z+bz+dz,k);
    }
    private static void pt(RiftVisuals.Sink v,double x,double y,double z,double a){
        v.vertex(x,y,z,.73f,1f,.76f,(float)a);
    }
    private TargetReticle(){}
}
