package com.example.orbitalcannon.client;
import java.io.*;
import java.nio.file.*;
public final class EdenPolygonMeshSmokeTest{
    static void reject(byte[] mesh,byte[] rig)throws Exception{
        try{EdenPolygonMesh.load(new ByteArrayInputStream(mesh),new ByteArrayInputStream(rig));}
        catch(IOException expected){return;}
        throw new AssertionError("Malformed rig accepted");
    }
    public static void main(String[] args)throws Exception{
        byte[] mesh=Files.readAllBytes(Path.of(args[0])),rig=Files.readAllBytes(Path.of(args[1]));
        var result=EdenPolygonMesh.load(new ByteArrayInputStream(mesh),new ByteArrayInputStream(rig));
        if(result.rigs.size()!=2||result.mesh.parts.size()!=2)throw new AssertionError("Part pairing");
        if(result.rigs.stream().filter(r->r.role()==0).count()!=1)throw new AssertionError("Core");
        byte[] bad=rig.clone();bad[8]=99;reject(mesh,bad);
        bad=rig.clone();bad[9]=100;reject(mesh,bad);
        bad=rig.clone();bad[10]=0x7f;bad[11]=(byte)0xc0;reject(mesh,bad);
        reject(mesh,java.util.Arrays.copyOf(rig,rig.length-1));
        System.out.println("PASS animated Eden mesh/rig pairing and malformed metadata rejection");
    }
}
