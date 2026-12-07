package com.example.orbitalcannon;

/** Circular one-chunk-width shaft, with the existing bedrock protection in the server. */
final class RiftShape {
    static final int RADIUS=8;
    static boolean contains(int dx,int dz){
        return (long)dx*dx+(long)dz*dz<RADIUS*RADIUS;
    }
    static int excavationDepth(int dx,int dz,int terrainHeight,int minY){
        return contains(dx,dz)?Math.max(0,terrainHeight-minY):0;
    }
    // Heightmaps return the first free Y, not the highest occupied Y.
    static int columnTop(int worldSurfaceHeight,int motionBlockingHeight){
        return Math.max(worldSurfaceHeight,motionBlockingHeight)-1;
    }
    static int columnBottom(int motionBlockingHeight,int depth,int minY){
        return Math.max(minY,motionBlockingHeight-depth);
    }
    private RiftShape(){}
}
