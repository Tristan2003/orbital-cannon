package com.example.orbitalcannon;
public final class BedrockExcavationSmokeTest {
    public static void main(String[] args){
        long total=0;
        for(int y:new int[]{-63,0,65,180,320})for(int bottom:new int[]{-64,0}){
            int available=Math.max(0,y-bottom);
            for(int x=-9;x<=9;x++)for(int z=-9;z<=9;z++){
                int d=RiftShape.excavationDepth(x,z,y,bottom,80);
                if(d!=(RiftShape.contains(x,z,80)?available:0))throw new AssertionError("depth");
                if(y==65&&bottom==-64)total+=d;
            }
        }
        if(total!=193L*129)throw new AssertionError("size");
        System.out.println("PASS full-depth circular shaft: "+total+" candidate positions at Y65/minY-64");
    }
}
