package com.example.orbitalcannon;
public final class RiftShapeSmokeTest {
    public static void main(String[] args){
        int columns=0;
        for(int x=-9;x<=9;x++)for(int z=-9;z<=9;z++){
            boolean inside=RiftShape.contains(x,z);
            if(inside!=(x*x+z*z<64)||inside!=RiftShape.contains(-x,z)||inside!=RiftShape.contains(z,x))throw new AssertionError("footprint");
            if(inside)columns++;
        }
        if(columns!=193||RiftShape.RADIUS!=8)throw new AssertionError("size");
        System.out.println("PASS circular chunk-sized footprint: "+columns+" columns");
    }
}
