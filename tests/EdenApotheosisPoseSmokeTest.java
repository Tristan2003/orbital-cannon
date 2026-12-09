package com.example.orbitalcannon.client;
public final class EdenApotheosisPoseSmokeTest{
    public static void main(String[] args){
        int tint=0xFF70A0FF;
        for(int mode=0;mode<8;mode++)for(float pulse:new float[]{.55f,1,1.26f})for(int style=0;style<=8;style++){
            var p=EdenApotheosisPose.sample(new EdenApotheosisPose.State(mode,true,true),style,pulse,tint);
            if(!Float.isFinite(p.scale())||p.scale()<.82f||p.scale()>1.29f||!Float.isFinite(p.twist()))throw new AssertionError("Unbounded pose");
            if(p.color()!=(EdenApotheosisPose.energy(style)?tint:0xFFFFFFFF))throw new AssertionError("Material tint");
        }
        var rev=new EdenApotheosisPose.State(2,false,false);
        var a=EdenApotheosisPose.sample(rev,2,1,tint);
        var b=EdenApotheosisPose.sample(rev,3,1,tint);
        if(a.scale()!=b.scale()||a.twist()!=b.twist())throw new AssertionError("Separated blade trim");
        if(a.scale()<=EdenApotheosisPose.sample(new EdenApotheosisPose.State(0,false,false),2,1,tint).scale())throw new AssertionError("Revenant flare");
        if(EdenApotheosisPose.sample(new EdenApotheosisPose.State(4,false,true),8,1,tint).scale()<=EdenApotheosisPose.sample(new EdenApotheosisPose.State(4,false,false),8,1,tint).scale())throw new AssertionError("Aegis opening");
        if(EdenApotheosisPose.valid(8,0)||!EdenApotheosisPose.valid(8,2)||EdenApotheosisPose.valid(99,2))throw new AssertionError("Style validation");
        System.out.println("PASS eight mode material poses, aligned trim and bounded deformation");
    }
}
