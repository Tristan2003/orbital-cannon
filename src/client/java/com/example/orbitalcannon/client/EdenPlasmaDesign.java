package com.example.orbitalcannon.client;
/** Pure bounded plasma geometry, in the native Eden model coordinate system.
 * Two ribbons per stream form crossed soft filaments; no particles or entities. */
final class EdenPlasmaDesign {
    static final int STREAMS=6,SEGMENTS=48;
    static final double CX=.5,CY=.94,CZ=.5;
    record Point(float x,float y,float z){}
    static int vertices(){return STREAMS*SEGMENTS*2*4;}
    static Point point(int stream,double t,double edge,int plane,double phase){
        double angle=(stream%2==0?1:-1)*(phase+Math.PI*2*t*(.44+.045*stream))+stream*Math.PI/3;
        double r=.28+.11*t+.018*Math.sin(angle*3+stream);
        double width=.009+.020*Math.sin(Math.PI*t);
        double x=(r+(plane==0?width*edge:0))*Math.cos(angle);
        double z=(r+(plane==0?width*edge:0))*Math.sin(angle);
        double y=.035*Math.sin(angle*2+phase)+.025*Math.sin(Math.PI*t)+(plane==1?width*edge:0);
        double tilt=stream==5?-.67:.30;
        return new Point((float)(CX+x),(float)(CY+y*Math.cos(tilt)-z*Math.sin(tilt)),(float)(CZ+y*Math.sin(tilt)+z*Math.cos(tilt)));
    }
    private EdenPlasmaDesign(){}
}
