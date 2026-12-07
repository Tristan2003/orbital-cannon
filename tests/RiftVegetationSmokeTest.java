package com.example.orbitalcannon;

/** Tests the exact bounds used by the server's top-down crater traversal. */
public final class RiftVegetationSmokeTest {
    private static void check(int surface,int terrain,int depth,int minY,int top,int bottom,int count) {
        int actualTop=RiftShape.columnTop(surface,terrain);
        int actualBottom=RiftShape.columnBottom(terrain,depth,minY);
        if(actualTop!=top || actualBottom!=bottom || Math.max(0,actualTop-actualBottom+1)!=count)
            throw new AssertionError("Incorrect column: "+actualTop+" to "+actualBottom);
    }
    public static void main(String[] args) {
        check(65,65,56,-64,64,9,56); // bare ground
        check(66,65,56,-64,65,9,57); // short grass / flower
        check(67,65,56,-64,66,9,58); // tall grass / tall flower
        check(67,65,1,-64,66,64,3); // shallow crater rim
        check(101,65,56,-64,100,9,92); // floating decoration above terrain
        check(2,-64,56,-64,1,-64,66); // floating plant, no solid terrain
        check(-60,-62,56,-64,-61,-64,4); // bottom clipping
        check(-64,-64,56,-64,-65,-64,0); // empty column
        System.out.println("PASS vegetation bounds: 8 cases");
    }
}
