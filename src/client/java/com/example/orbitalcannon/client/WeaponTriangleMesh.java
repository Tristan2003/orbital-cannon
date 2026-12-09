package com.example.orbitalcannon.client;
import java.io.*;
import java.util.*;
/** Immutable bounded triangle stream. One 8-float vertex: xyz, normal xyz, uv. */
final class WeaponTriangleMesh {
    static final int MAX_TRIANGLES=24000;
    record Vertex(float x,float y,float z,float nx,float ny,float nz,float u,float v){}
    record Part(String texture,boolean emissive,List<Vertex> vertices){
        Part {vertices=List.copyOf(vertices);}
    }
    final List<Part> parts;
    final float[] bounds;
    private WeaponTriangleMesh(List<Part> parts,float[] bounds){this.parts=List.copyOf(parts);this.bounds=bounds.clone();}
    static WeaponTriangleMesh load(InputStream stream)throws IOException{
        try(var in=new DataInputStream(new BufferedInputStream(stream))){
            if(in.readInt()!=0x45484d31)throw new IOException("Expected EHM1 mesh");
            int count=in.readInt(),total=0;
            if(count<1||count>32)throw new IOException("Invalid material count");
            var parts=new ArrayList<Part>();
            float[] b={Float.POSITIVE_INFINITY,Float.POSITIVE_INFINITY,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY,Float.NEGATIVE_INFINITY,Float.NEGATIVE_INFINITY};
            for(int p=0;p<count;p++){
                String texture=in.readUTF();
                if(!texture.matches("[a-z0-9_/-]{1,120}\\.png")||texture.contains(".."))throw new IOException("Invalid texture path");
                boolean emissive=in.readBoolean();
                int n=in.readInt();
                if(n<=0||n%3!=0||n>MAX_TRIANGLES*3-total)throw new IOException("Triangle budget exceeded");
                total+=n;
                var vertices=new ArrayList<Vertex>(n);
                for(int i=0;i<n;i++){
                    float[] v=new float[8];
                    for(int k=0;k<8;k++){v[k]=in.readFloat();if(!Float.isFinite(v[k]))throw new IOException("Non-finite vertex");}
                    for(int k=0;k<3;k++){
                        if(Math.abs(v[k])>4)throw new IOException("Vertex out of bounds");
                        b[k]=Math.min(b[k],v[k]);b[k+3]=Math.max(b[k+3],v[k]);
                    }
                    float l=(float)Math.sqrt(v[3]*v[3]+v[4]*v[4]+v[5]*v[5]);
                    if(l<.001f||l>2||Math.abs(v[6])>64||Math.abs(v[7])>64)throw new IOException("Invalid normal or UV");
                    vertices.add(new Vertex(v[0],v[1],v[2],v[3]/l,v[4]/l,v[5]/l,v[6],v[7]));
                }
                parts.add(new Part(texture,emissive,vertices));
            }
            if(in.read()!=-1)throw new IOException("Unexpected trailing data");
            return new WeaponTriangleMesh(parts,b);
        }
    }
}
