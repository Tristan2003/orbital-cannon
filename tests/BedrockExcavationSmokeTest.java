package com.example.orbitalcannon;
public final class BedrockExcavationSmokeTest {
 public static void main(String[] args){
  int total=0,shaft=0;
  for(int y:new int[]{-63,0,65,180,320})for(int bottom:new int[]{-64,0}){
   int available=Math.max(0,y-bottom);
   for(int x=-65;x<=65;x++)for(int z=-65;z<=65;z++){
    int d=RiftShape.excavationDepth(x,z,y,bottom); double r=Math.hypot(x,z);
    if(d<0||d>available||d!=RiftShape.excavationDepth(-x,z,y,bottom))throw new AssertionError("bounds");
    if(r<=23&&d!=available)throw new AssertionError("shaft");
    if(r>=64&&d!=0)throw new AssertionError("outside");
    if(y==65&&bottom==-64){total+=d;if(r<=23)shaft++;}
   }
  }
  if(RiftShape.columnBottom(65,RiftShape.excavationDepth(0,0,65,-64),-64)!=-64)throw new AssertionError("bottom");
  System.out.println("PASS bedrock excavation: "+shaft+" full-depth columns; "+total+" candidate positions at Y=65/minY=-64");
 }
}
