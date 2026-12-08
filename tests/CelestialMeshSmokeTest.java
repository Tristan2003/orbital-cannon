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
        for(double open:new double[]{0,.01,.5,1})for(double hp:new double[]{0,.5,1})for(double hit:new double[]{0,1}){
            int[] ward={0};
            CelestialMesh.aegis((x,y,z,r,g,b,a)->{
                if(!Double.isFinite(x+y+z)||Math.abs(x)>1.2||Math.abs(y)>1.3||Math.abs(z)>.2||
                    !Float.isFinite(a)||a<0||a>1)throw new AssertionError("invalid ward vertex");
                ward[0]++;
            },open,hp,hit);
            if(open==0?ward[0]!=0:ward[0]!=408)throw new AssertionError("ward geometry budget "+ward[0]);
        }
        for(int detail:new int[]{12,24,40,64})for(int k=0;k<4;k++)for(double age=0;age<=16;age+=.25){
            int[] vertices={0};
            CelestialMesh.Sink effect=(x,y,z,r,g,b,a)->{
                if(!Double.isFinite(x+y+z)||Math.abs(x)>10||Math.abs(y)>10||Math.abs(z)>10||a<0||a>1||!Float.isFinite(a))
                    throw new AssertionError("divine vertex");
                vertices[0]++;
            };
            CelestialMesh.divine(effect,k,age,detail);CelestialMesh.divineShadow(effect,k,age);
            if(vertices[0]%4!=0||vertices[0]>2200)throw new AssertionError("divine budget "+vertices[0]);
            if(age==0&&vertices[0]==0)throw new AssertionError("empty effect "+k);
        }
        System.out.println("PASS celestial GPU mesh "+frames+" frames; peak "+peak+" vertices; Aegis 408 bounded vertices");
    }
}
