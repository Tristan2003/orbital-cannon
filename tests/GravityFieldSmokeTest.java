package com.example.orbitalcannon;
public final class GravityFieldSmokeTest {
    static GravityField.Force f(int age,int lane,double x,double y,double z,double ground){
        return GravityField.force(GravityField.DEFAULT,GravityField.frame(age,20),lane,x,y,z,0,0,0,ground,1);
    }
    public static void main(String[] args){
        if(GravityField.DEFAULT.radius()!=500)throw new AssertionError("radius");
        if(f(0,0,20,0,0,0)!=GravityField.ZERO||f(180,0,500,0,0,0)!=GravityField.ZERO||
           f(240,0,20,0,0,0)!=GravityField.ZERO)throw new AssertionError("inactive zone");
        for(double x:new double[]{100,200,300,450,480,490,499}){
            var pull=f(120,0,x,0,0,0);
            if(!(pull.x()<0&&pull.z()>0&&pull.y()>0))throw new AssertionError("remote capture "+x);
        }
        var high=f(180,0,150,65,0,65);
        if(high.y()<=0)throw new AssertionError("mountain lift");
        var elevated=f(180,0,150,100,0,0);
        if(elevated.y()>=0)throw new AssertionError("altitude recovery");
        var main=f(180,0,29,0,0,0);
        if(main.z()<=0)throw new AssertionError("main orbit");
        var frame=GravityField.frame(170,20);
        var orb=frame.secondaries()[0];
        if(frame.secondaries()[5]!=null||orb==null||Math.abs(Math.hypot(orb.x(),orb.z())-78)>1e-6)
            throw new AssertionError("secondary timing/position");
        var secondary=f(170,1,orb.x()+15,0,orb.z(),0);
        var samePosMain=f(170,0,orb.x()+15,0,orb.z(),0);
        if(secondary.equals(samePosMain))throw new AssertionError("no secondary steering");
        if(Math.hypot(GravityField.frame(238,20).secondaries()[0].x(),
                      GravityField.frame(238,20).secondaries()[0].z())>1)
            throw new AssertionError("orb convergence");
        for(int age=40;age<240;age++)for(int lane=0;lane<14;lane++){
            var a=GravityField.force(GravityField.DEFAULT,GravityField.frame(age,20),lane,10,0,0,99,-99,99,0,.15);
            if(!Double.isFinite(a.x()+a.y()+a.z())||Math.abs(a.x())>GravityField.MAX_ACCEL_XZ||
               Math.abs(a.z())>GravityField.MAX_ACCEL_XZ||Math.abs(a.y())>GravityField.MAX_ACCEL_Y)
                throw new AssertionError("unbounded steering");
        }
        // Simple drag/gravity proxy, not a substitute for Minecraft runtime.
        double x=450,y=0,z=0,vx=0,vy=0,vz=0;
        double minRadius=450,maxHeight=0;
        for(int age=40;age<240;age++){
            var a=GravityField.force(GravityField.DEFAULT,GravityField.frame(age,20),0,x,y,z,vx,vy,vz,0,1);
            vx=(vx+a.x())*.91;vz=(vz+a.z())*.91;vy=(vy+a.y()-.08)*.98;
            x+=vx;z+=vz;y=Math.max(0,y+vy);
            minRadius=Math.min(minRadius,Math.hypot(x,z));maxHeight=Math.max(maxHeight,y);
        }
        if(minRadius>150||maxHeight<12)throw new AssertionError("remote lift/capture "+minRadius+" "+maxHeight);
        System.out.println("PASS 500-block capture, local lift, secondary timing, orbital lanes, convergence and bounded steering");
    }
}
