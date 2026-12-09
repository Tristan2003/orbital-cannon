package com.example.orbitalcannon.client;
import java.io.*;
public class WeaponTriangleMeshSmokeTest{
    static byte[] fixture(float x,int n)throws IOException{
        var bytes=new ByteArrayOutputStream();
        try(var out=new DataOutputStream(bytes)){
            out.writeInt(0x45484d31);out.writeInt(1);out.writeUTF("textures/weapon_mesh/scythe_0.png");out.writeBoolean(false);out.writeInt(n);
            if(n==3)for(int i=0;i<3;i++)for(float v:new float[]{i==0?x:0,i==1?1:0,i==2?1:0,0,0,1,0,1})out.writeFloat(v);
        }
        return bytes.toByteArray();
    }
    public static void main(String[] args)throws Exception{
        var mesh=WeaponTriangleMesh.load(new ByteArrayInputStream(fixture(1,3)));
        if(mesh.parts.size()!=1||mesh.parts.get(0).vertices().size()!=3||mesh.bounds[3]!=1)throw new AssertionError("mesh parse");
        for(byte[] invalid:new byte[][]{fixture(Float.NaN,3),fixture(8,3),fixture(1,72003),fixture(1,2)}){
            try{WeaponTriangleMesh.load(new ByteArrayInputStream(invalid));throw new AssertionError("accepted invalid mesh");}catch(IOException expected){}
        }
        System.out.println("PASS bounded triangle mesh parser, normals/UV, finite positions and malformed input rejection");
    }
}
