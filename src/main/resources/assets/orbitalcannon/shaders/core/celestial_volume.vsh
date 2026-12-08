#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;mat4 TextureMat;vec4 ColorModulator;vec3 ModelOffset;
};
layout(std140) uniform Projection {mat4 ProjMat;};
layout(location=0) in vec3 Position;
layout(location=1) in vec4 Color;
layout(location=0) out vec2 uv;
layout(location=1) flat out vec4 field;
layout(location=2) flat out vec4 params;
layout(location=3) flat out mat4 inverseVP;
void main(){
    mat4 vp=ProjMat*ModelViewMat;
    inverseVP=inverse(vp);
    int code=int(round(Color.r*255.));
    int kind=code/32;
    vec2 corner=vec2(float((code%32)/16),Color.g);
    float size=Color.b*Color.b*25.;
    field=vec4(Position,size);
    params=vec4(float(kind),Color.a,TextureMat[3].w,TextureMat[0][0]);
    // Project a conservative world-space bounding box; if it crosses the
    // near plane use the full viewport. Camera-inside volumes remain valid.
    vec3 extent=kind==0?vec3(2.4,size,2.4):kind==1?vec3(size*2.9,size*4.5,size*2.9):vec3(size+1.5);
    vec2 lo=vec2(1e8),hi=vec2(-1e8);
    bool nearCross=false,front=false;
    for(int i=0;i<8;i++){
        vec3 signv=vec3((i&1)==0?-1.:1.,(i&2)==0?-1.:1.,(i&4)==0?-1.:1.);
        vec4 p=vp*vec4(Position+extent*signv,1.);
        if(p.w<=.02){nearCross=true;continue;}
        front=true;vec2 q=p.xy/p.w;lo=min(lo,q);hi=max(hi,q);
    }
    if(!front||size<=.001||Color.a<=.001){gl_Position=vec4(2.,2.,0.,1.);uv=vec2(1.5);return;}
    if(nearCross){lo=vec2(-1.);hi=vec2(1.);}
    vec2 ndc=mix(lo,hi,corner);
    gl_Position=vec4(ndc,0.,1.);uv=ndc*.5+.5;
}
