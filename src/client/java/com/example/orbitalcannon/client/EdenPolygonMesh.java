package com.example.orbitalcannon.client;
import java.io.*;
import java.util.*;
/** EHA1 sidecar: part-local spin axis and GeckoLib driver per EHM1 part. */
final class EdenPolygonMesh {
    static final String[] DRIVERS={"horizon","disk_inner","disk_outer","orbit"};
    record Rig(int role,float x,float y,float z,int turns,int style){}
    final WeaponTriangleMesh mesh;
    final List<Rig> rigs;
    private EdenPolygonMesh(WeaponTriangleMesh mesh,List<Rig> rigs){this.mesh=mesh;this.rigs=List.copyOf(rigs);}
    static EdenPolygonMesh load(InputStream geometry,InputStream sidecar)throws IOException{
        var mesh=WeaponTriangleMesh.load(geometry);
        try(var in=new DataInputStream(new BufferedInputStream(sidecar))){
            int magic=in.readInt();boolean styled=magic==0x45484132;
            if((magic!=0x45484131&&!styled)||in.readInt()!=mesh.parts.size())throw new IOException("EHA part count mismatch");
            var rigs=new ArrayList<Rig>();int cores=0;
            for(var part:mesh.parts){
                int role=in.readUnsignedByte(),turns=in.readByte();
                float x=in.readFloat(),y=in.readFloat(),z=in.readFloat();
                double n=Math.sqrt(x*x+y*y+z*z);
                if(role>=DRIVERS.length||!Double.isFinite(n)||n<.99||n>1.01||Math.abs(turns)>3||role==0&&turns!=0||role!=0&&turns==0)throw new IOException("Invalid Eden ring rig");
                int style=styled?in.readUnsignedByte():EdenApotheosisPose.LEGACY;
                if(styled&&!EdenApotheosisPose.valid(style,role))throw new IOException("Invalid Eden material group");
                if(role==0)cores++;
                rigs.add(new Rig(role,x,y,z,turns,style));
            }
            if(cores!=1||in.read()!=-1)throw new IOException("Expected one core and no trailing data");
            return new EdenPolygonMesh(mesh,rigs);
        }
    }
}
