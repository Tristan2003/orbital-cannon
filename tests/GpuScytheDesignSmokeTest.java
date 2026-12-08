package com.example.orbitalcannon.client;
public class GpuScytheDesignSmokeTest{
    public static void main(String[] args){
        int count=GpuScytheDesign.vertexCount();
        if(count<8000||count>16000)throw new AssertionError("vertex budget "+count);
        for(int[] p:GpuScytheDesign.PIECES){
            for(int phase=0;phase<=8;phase++)for(int i=0;i<=p[1];i++)for(int j=0;j<=p[2];j++){
                var q=GpuScytheDesign.sample(p[0],i/(double)p[1],j/(double)p[2],phase/8.,p[3]);
                for(float x:new float[]{q.x(),q.y(),q.z(),q.dx(),q.dy(),q.dz()})if(!Float.isFinite(x))throw new AssertionError("nonfinite");
                // Conservative bound: largest shader multiplier across all parts <1.8.
                if(q.x()-1.8*Math.abs(q.dx())<GpuScytheDesign.MIN_X||q.x()+1.8*Math.abs(q.dx())>GpuScytheDesign.MAX_X||
                   q.y()-1.8*Math.abs(q.dy())<GpuScytheDesign.MIN_Y||q.y()+1.8*Math.abs(q.dy())>GpuScytheDesign.MAX_Y||
                   q.z()-1.8*Math.abs(q.dz())<GpuScytheDesign.MIN_Z||q.z()+1.8*Math.abs(q.dz())>GpuScytheDesign.MAX_Z)
                    throw new AssertionError("extent: "+p[0]+" "+q);
            }
        }
        var tip=GpuScytheDesign.sample(1,1,0,0,0);
        var mid=GpuScytheDesign.sample(1,.5,0,0,0);
        if(tip.x()<.8||tip.y()>=mid.y()-.35||tip.y()<.30)throw new AssertionError("shallow hooked blade");
        for(int i=0;i<=100;i++){
            double t=i/100.;
            var blade=GpuScytheDesign.sample(1,t,0,0,0);
            var edge=GpuScytheDesign.sample(6,t,0,0,0);
            double width=GpuScytheDesign.bladeWidth(t);
            if(Math.hypot(edge.x()-(blade.x()-blade.dx()*width),edge.y()-(blade.y()-blade.dy()*width))>1e-6)
                throw new AssertionError("misaligned cutting edge "+t);
        }
        var ring0=GpuScytheDesign.sample(2,0,0,0,0);
        var ring1=GpuScytheDesign.sample(2,0,0,.25,0);
        if(Math.abs(ring0.x()-ring1.x())<.05)throw new AssertionError("ring motion");
        System.out.println("PASS GPU Revenant scaffold, bounds, moving collars and hooked silhouette: "+count+" vertices");
    }
}
