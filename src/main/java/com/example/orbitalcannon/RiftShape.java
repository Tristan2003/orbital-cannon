package com.example.orbitalcannon;

/** Pure deterministic crater geometry shared by server and standalone tests. */
final class RiftShape {
    static final int RADIUS=64, DEPTH=56, STEP_BUDGET=2400, SHAFT_RADIUS=23;
    static int depth(int dx,int dz) {
        double r=Math.hypot(dx,dz)/RADIUS;
        if(r>=1) return 0;
        return Math.max(1,(int)Math.round(DEPTH*Math.pow(1-r*r,1.45)));
    }
    /** Full-depth central shaft; smoothly taper shoulders to the original crater rim. */
    static int excavationDepth(int dx,int dz,int terrainHeight,int minY){
        int original=depth(dx,dz);
        if(original==0)return 0;
        int available=Math.max(0,terrainHeight-minY);
        double r=Math.hypot(dx,dz);
        if(r<=SHAFT_RADIUS)return available;
        double q=Math.max(0,Math.min(1,(RADIUS-r)/(RADIUS-SHAFT_RADIUS)));
        double fraction=q*q*(3-2*q);
        return Math.min(available,Math.max(original,(int)Math.round(available*fraction)));
    }
    // Heightmaps return the first free Y, not the highest occupied Y.
    static int columnTop(int worldSurfaceHeight,int motionBlockingHeight) {
        return Math.max(worldSurfaceHeight,motionBlockingHeight)-1;
    }
    static int columnBottom(int motionBlockingHeight,int depth,int minY) {
        return Math.max(minY,motionBlockingHeight-depth);
    }
    private RiftShape() {}
}
