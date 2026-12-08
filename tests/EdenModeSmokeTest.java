package com.example.orbitalcannon;
public final class EdenModeSmokeTest {
    public static void main(String[] args){
        if(EdenMode.values().length!=8)throw new AssertionError("eight modes");
        for(int i=0;i<8;i++)if(!EdenMode.valid(i)||EdenMode.fromId(i).ordinal()!=i||EdenMode.fromId(i).melee()!=(i<3))throw new AssertionError("mode "+i);
        if(EdenMode.valid(-1)||EdenMode.valid(8)||EdenMode.fromId(Integer.MAX_VALUE)!=EdenMode.SERAPH)throw new AssertionError("validation");
        System.out.println("PASS Eden Apple stable mode IDs and controls");
    }
}
