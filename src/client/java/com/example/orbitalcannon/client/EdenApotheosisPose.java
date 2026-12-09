package com.example.orbitalcannon.client;
/** Material groups in EHA2. All values are presentation-only.
 * Different parts of a rigid shell use the same group transform to keep inlays aligned. */
final class EdenApotheosisPose {
    static final int LEGACY=-1,CORE=0,PLASMA=1,BLADE_ENERGY=2,BLADE_METAL=3,CROWN_ENERGY=4,CROWN_METAL=5,SHELL_ENERGY=6,SHELL_METAL=7,SHELL_OBSIDIAN=8;
    record State(int mode,boolean charging,boolean guarding){}
    record Pose(float scale,float twist,int color){}
    // shell, crown, blades, plasma, twist radians. Stable mode ordinal order.
    private static final float[][] PROFILES={
        {1.00f,1.04f,1.04f,1.02f,0f},      // Seraph
        {1.04f,1.16f,.96f,1.02f,.10f},    // Judgement
        {.96f,.96f,1.18f,1.06f,-.14f},    // Revenant
        {.92f,1.02f,1.00f,1.12f,.08f},    // Horizon
        {1.12f,.96f,.94f,1.00f,0f},       // Aegis
        {1.08f,1.10f,1.02f,1.10f,.12f},   // Halo
        {1.00f,1.12f,1.11f,1.04f,-.10f},  // Cherub
        {1.03f,1.08f,1.13f,1.14f,.18f}    // Choir
    };
    static boolean energy(int style){return style==PLASMA||style==BLADE_ENERGY||style==CROWN_ENERGY||style==SHELL_ENERGY;}
    static boolean valid(int style,int role){
        return style>=CORE&&style<=SHELL_OBSIDIAN&&(style==CORE)==(role==0)
            &&(style!=PLASMA||role==1||role==2)
            &&(style!=BLADE_ENERGY&&style!=BLADE_METAL||role==2)
            &&(style!=CROWN_ENERGY&&style!=CROWN_METAL||role==3)
            &&(style<SHELL_ENERGY||role==2);
    }
    static Pose sample(State state,int style,float rootScale,int tint){
        if(style==LEGACY)return new Pose(1,0,tint);
        if(style==CORE)return new Pose(1,0,0xFFFFFFFF);
        int mode=state.mode()>=0&&state.mode()<8?state.mode():0;
        float[] p=PROFILES[mode];
        float pulse=Math.max(-.35f,Math.min(.30f,Float.isFinite(rootScale)?rootScale-1:0));
        float charge=state.charging()&&mode==3?1:0,guard=state.guarding()&&mode==4?1:0;
        float scale,twist;
        switch(style){
            case PLASMA->{scale=p[3]+.20f*pulse+.04f*charge;twist=p[4]*.5f;}
            case BLADE_ENERGY,BLADE_METAL->{scale=p[2]+.35f*pulse+.03f*charge;twist=p[4];}
            case CROWN_ENERGY,CROWN_METAL->{scale=p[1]+.16f*pulse;twist=-p[4]*.6f;}
            default->{scale=p[0]+.42f*pulse+.06f*guard;twist=p[4]*.2f;}
        }
        return new Pose(Math.max(.82f,Math.min(1.29f,scale)),twist,energy(style)?tint:0xFFFFFFFF);
    }
    private EdenApotheosisPose(){}
}
