package com.example.orbitalcannon.client;

public final class VoidContoursSmokeTest {
    private static ContourTerrain.Snapshot sample(int step,ContourTerrain.Sampler sampler){
        var builder=new ContourTerrain.Builder(200.5,-400.5,step);
        ContourTerrain.Snapshot snapshot=null;
        long now=0;int total=0;
        while(snapshot==null){
            int[] reads={0};snapshot=builder.advance((x,z)->{reads[0]++;return sampler.height(x,z);},1024,now);
            if(reads[0]>1024)throw new AssertionError("sampling budget");
            total+=reads[0];now+=16_000_000;
            if(total>110000)throw new AssertionError("snapshot never completed");
        }
        int[] reads={0};var previous=snapshot;
        var cached=builder.advance((x,z)->{reads[0]++;return 0;},1024,now);
        if(cached!=previous||reads[0]!=0)throw new AssertionError("refresh throttling");
        if(!snapshot.matches(200.5,-400.5)||snapshot.matches(200.5,-401.5))throw new AssertionError("target identity");
        return snapshot;
    }
    public static void main(String[] args){
        long frames=0;int peak=0;
        for(int n:new int[]{12,24,40,64}){
            int step=n==12?4:n==24?3:2;
            var terrain=sample(step,(x,z)->x>220&&z<-410?ContourTerrain.UNKNOWN:64+(int)(8*Math.sin(x*.1)+10*Math.cos(z*.11)));
            for(double age=0;age<=400;age+=4){
                var f=new RiftVisuals.Frame(age,240,160,1,n);
                int[] vertices={0};
                VoidContours.mesh((x,y,z,r,g,b,a)->{
                    if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)||y<35||y>100)throw new AssertionError("height");
                    for(float q:new float[]{r,g,b,a})if(!Float.isFinite(q)||q<0||q>1)throw new AssertionError("color");
                    vertices[0]++;
                },f,0,0,0,0,terrain);
                if(vertices[0]%4!=0||vertices[0]>160000)throw new AssertionError("mesh size "+vertices[0]);
                if(age>=100&&age<=240&&vertices[0]==0)throw new AssertionError("missing contours");
                if((age==0||age>=368)&&vertices[0]!=0)throw new AssertionError("not faded");
                peak=Math.max(peak,vertices[0]);frames++;
            }
        }
        var f=new RiftVisuals.Frame(180,240,160,1,64);
        var flat=sample(2,(x,z)->74);
        int[] count={0};
        VoidContours.mesh((x,y,z,r,g,b,a)->{if(Math.abs(y-24.035)>1e-6)throw new AssertionError("camera-relative terrain height");count[0]++;},f,0,0,0,50,flat);
        if(count[0]==0)throw new AssertionError("empty flat mesh");
        var unknown=sample(2,(x,z)->ContourTerrain.UNKNOWN);
        VoidContours.mesh((x,y,z,r,g,b,a)->{throw new AssertionError("unloaded terrain rendered");},f,0,0,0,0,unknown);
        VoidContours.mesh((x,y,z,r,g,b,a)->{throw new AssertionError("missing snapshot rendered");},f,0,0,0,0,null);
        // A later completed sweep must publish new terrain without mutating old snapshots.
        var b=new ContourTerrain.Builder(0.5,0.5,4);ContourTerrain.Snapshot first=null,second=null;long now=0;
        while(first==null){first=b.advance((x,z)->70,1024,now);now+=16_000_000;}
        now+=250_000_000;
        do{second=b.advance((x,z)->31,1024,now);now+=16_000_000;}while(second==first);
        if(first.height(20,20)!=70||second.height(20,20)!=31)throw new AssertionError("crater refresh");
        System.out.println("PASS contour animation frames="+frames+", peak contour vertices="+peak+", bounded sampling, unloaded chunks, camera height, snapshot refresh");
    }
}
