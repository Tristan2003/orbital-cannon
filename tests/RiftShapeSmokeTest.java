package com.example.orbitalcannon;
public final class RiftShapeSmokeTest {
    public static void main(String[] args) {
        int count=0,columns=0;
        for(int x=-RiftShape.RADIUS-1;x<=RiftShape.RADIUS+1;x++)for(int z=-RiftShape.RADIUS-1;z<=RiftShape.RADIUS+1;z++){
            int d=RiftShape.depth(x,z);
            if(d<0||d>RiftShape.DEPTH||d!=RiftShape.depth(-x,-z)||d!=RiftShape.depth(z,x))throw new AssertionError();
            if(Math.hypot(x,z)>=RiftShape.RADIUS&&d!=0)throw new AssertionError();
            count+=d;if(d>0)columns++;
        }
        if(RiftShape.depth(0,0)!=56||count<250000||count>RiftShape.STEP_BUDGET*400)throw new AssertionError();
        System.out.println("PASS crater: "+columns+" columns, "+count+" maximum blocks, "+((count+RiftShape.STEP_BUDGET-1)/RiftShape.STEP_BUDGET)+" batches");
    }
}
