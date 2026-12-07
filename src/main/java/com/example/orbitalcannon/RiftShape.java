package com.example.orbitalcannon;

/** Circular shaft matching the configured main singularity's full horizontal radius. */
final class RiftShape {
    static boolean contains(int dx,int dz,int radiusTenths){
        return 100L*((long)dx*dx+(long)dz*dz)<(long)radiusTenths*radiusTenths;
    }
    static int excavationDepth(int dx,int dz,int terrainHeight,int minY,int radiusTenths){
        return contains(dx,dz,radiusTenths)?Math.max(0,terrainHeight-minY):0;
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
