package com.example.orbitalcannon;
public final class GravityFieldSmokeTest {
    public static void main(String[] args){
        var s=GravityField.DEFAULT;
        var start=GravityField.force(s,0,20,0,0,0,0,0,30);
        var outside=GravityField.force(s,180,201,0,0,0,0,0,30);
        var hold=GravityField.force(s,240,20,0,0,0,0,0,30);
        var disabled=GravityField.force(new GravityField.Settings(0,120),180,20,0,0,0,0,0,30);
        if(start!=GravityField.ZERO||outside!=GravityField.ZERO||hold!=GravityField.ZERO||disabled!=GravityField.ZERO)throw new AssertionError("inactive zone");
        var orbit=GravityField.force(s,180,20,0,0,0,0,0,30);
        var collapse=GravityField.force(s,239,20,0,0,0,0,0,30);
        if(!(orbit.x()<0&&orbit.z()>0&&orbit.y()>0&&collapse.x()<orbit.x()&&Math.abs(collapse.z())<orbit.z()))throw new AssertionError("orbital convergence");
        var below=GravityField.force(s,180,0,-20,0,0,0,0,30);
        var above=GravityField.force(s,180,0,30,0,0,0,0,30);
        if(!(below.y()>0&&above.y()<0))throw new AssertionError("vertical pull");
        var center=GravityField.force(s,239,0,0,0,0,0,0,30);
        if(!Double.isFinite(center.x()+center.y()+center.z()))throw new AssertionError("singularity NaN");
        for(int t=40;t<240;t++){
            var f=GravityField.force(s,t,10,0,0,99,-99,99,30);
            if(Math.abs(f.x())>.42||Math.abs(f.y())>.35||Math.abs(f.z())>.42)throw new AssertionError("unbounded steering");
        }
        if(s.strength()!=100||s.radius()!=200)throw new AssertionError("locked gravity");
        var far=GravityField.force(s,180,150,0,0,0,0,0,30);
        if(!(far.x()<0))throw new AssertionError("extended attraction range");
        System.out.println("PASS gravity activation, radius, orbital direction, vertical pull, collapse and bounded forces");
    }
}
