package com.example.orbitalcannon;
public final class RiftShapeSmokeTest {
    public static void main(String[] args){
        int previous=0;
        for(int r:new int[]{50,80,125,300,650}){
            int columns=0;
            for(int x=-66;x<=66;x++)for(int z=-66;z<=66;z++){
                boolean inside=RiftShape.contains(x,z,r);
                if(inside!=(100L*(x*x+z*z)<(long)r*r)||inside!=RiftShape.contains(-x,z,r)||inside!=RiftShape.contains(z,x,r))throw new AssertionError("footprint");
                if(inside)columns++;
            }
            if(columns<=previous||(r==80&&columns!=193))throw new AssertionError("size");
            previous=columns;
        }
        if(StrikeRadius.parse("12.5")!=125||StrikeRadius.parse("NaN")!=300||StrikeRadius.parse("66")!=300||StrikeRadius.parse("4")!=300)throw new AssertionError("config validation");
        System.out.println("PASS scaled circular footprint and radius validation");
    }
}
