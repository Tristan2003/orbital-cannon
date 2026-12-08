package com.example.orbitalcannon.client;
public final class CelestialMeshSmokeTest {
    public static void main(String[] args){
        int peak=0,frames=0;
        for(int n:new int[]{12,24,40,64})for(int kind=0;kind<6;kind++){
            int life=new int[]{42,120,59,239,14,14}[kind];
            for(double age=0;age<=life;age+=.5){
                int[] count={0};
                CelestialMesh.Sink sink=(x,y,z,r,g,b,a)->{
                    if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)||
                        !Float.isFinite(a)||a<0||a>1||r<0||r>1||g<0||g>1||b<0||b>1)
                        throw new AssertionError("invalid vertex");
                    if(Math.abs(x-17)>64||Math.abs(y+9)>64||Math.abs(z-33)>64)throw new AssertionError("mesh extent");
                    count[0]++;
                };
                CelestialMesh.shadow(sink,kind,age,17,-9,33,n);
                CelestialMesh.mesh(sink,kind,age,17,-9,33,n);
                if(count[0]%4!=0||count[0]>16000)throw new AssertionError("quad budget "+count[0]);
                peak=Math.max(peak,count[0]);frames++;
            }
        }
        int[] count={0};
        CelestialMesh.bolt((x,y,z,r,g,b,a)->{if(!Double.isFinite(x+y+z)||a<0||a>1)throw new AssertionError("bolt");count[0]++;},0,0,0,0,18,0,2);
        if(count[0]==0||count[0]%4!=0)throw new AssertionError("bolt quads");
        System.out.println("PASS celestial GPU mesh "+frames+" frames; peak "+peak+" vertices");
    }
}
