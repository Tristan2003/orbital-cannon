package com.example.orbitalcannon.client;
public final class RealisticRiftSmokeTest {
 public static void main(String[] args){
   long frames=0;int peak=0;
   for(int n:new int[]{12,24,40,64})for(boolean preview:new boolean[]{false,true}){
     double c=preview?120:240,h=preview?10:160,u=preview?.19:1;
     for(double age=0;age<c+160;age+=.25){
       var f=new RiftVisuals.Frame(age,c,h,u,n);int[] count={0};
       RiftVisuals.Sink check=(x,y,z,r,g,b,a)->{if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))throw new AssertionError("position");for(float q:new float[]{r,g,b,a})if(!Float.isFinite(q)||q<0||q>1)throw new AssertionError("color");count[0]++;};
       RealisticRift.mesh(check,f,0,0,-200,true);if(count[0]%4!=0||count[0]>40000||(age>c*.20&&age<c&&count[0]==0))throw new AssertionError("quads "+count[0]+" @ "+age);
       peak=Math.max(peak,count[0]);frames++;
     }
   }
   for(double[] pos:new double[][]{{0,-160,-200},{0,100,0},{80,-20,90},{-400,20,50}}){
     var f=new RiftVisuals.Frame(180,240,160,1,64);int[] n={0};
     boolean emitted=RealisticRift.proxy((x,y,z,r,g,b,a)->{if(!Double.isFinite(x+y+z))throw new AssertionError("proxy");n[0]++;},f,pos[0],pos[1],pos[2]);
     if(emitted!=(n[0]==4))throw new AssertionError("proxy count");
   }
   System.out.println("PASS realistic geometry frames="+frames+" peak="+peak);
 }
}
