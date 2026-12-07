package com.example.orbitalcannon.client;

import java.util.Arrays;

/** Immutable height samples for the late composite. No Minecraft or GPU calls here.
 * The extraction thread fills a bounded working grid and publishes complete snapshots. */
final class ContourTerrain {
    static final int UNKNOWN=Integer.MIN_VALUE;
    static final int RADIUS=160;
    @FunctionalInterface interface Sampler { int height(int x,int z); }
    record Snapshot(double centerX,double centerZ,int minX,int minZ,int step,int size,int[] heights) {
        int height(int ix,int iz){return ix<0||iz<0||ix>=size||iz>=size?UNKNOWN:heights[iz*size+ix];}
        double x(int ix){return minX+(double)ix*step-centerX;}
        double z(int iz){return minZ+(double)iz*step-centerZ;}
        boolean matches(double x,double z){return x==centerX&&z==centerZ;}
    }
    static final class Builder {
        private final double x,z;
        private final int minX,minZ,step,size;
        private final int[] working;
        private int cursor;
        private long nextSweep;
        private Snapshot snapshot;
        Builder(double x,double z,int step){
            this.x=x;this.z=z;this.step=Math.max(1,step);
            minX=(int)Math.floor(x)-RADIUS;minZ=(int)Math.floor(z)-RADIUS;
            size=(RADIUS*2+this.step-1)/this.step;
            working=new int[size*size];Arrays.fill(working,UNKNOWN);
        }
        boolean matches(double x,double z,int step){return this.x==x&&this.z==z&&this.step==step;}
        Snapshot advance(Sampler sampler,int budget,long now){
            if(cursor==0&&now<nextSweep)return snapshot;
            while(budget-->0&&cursor<working.length){
                int ix=cursor%size,iz=cursor/size;
                working[cursor++]=sampler.height(minX+ix*step+step/2,minZ+iz*step+step/2);
            }
            if(cursor==working.length){
                snapshot=new Snapshot(x,z,minX,minZ,step,size,working.clone());
                cursor=0;nextSweep=now+200_000_000L;
            }
            return snapshot;
        }
    }
    private ContourTerrain(){}
}
