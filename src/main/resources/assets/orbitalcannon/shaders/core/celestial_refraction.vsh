#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};
layout(std140) uniform Projection {mat4 ProjMat;};
layout(location=0) in vec3 Position;
layout(location=1) in vec4 Color;
layout(location=0) out vec2 uv;
layout(location=1) flat out vec4 lens;
layout(location=2) flat out vec4 optical;
layout(location=3) flat out mat4 inverseVP;
void main(){
    mat4 vp=ProjMat*ModelViewMat;
    vec4 clip=vp*vec4(Position,1.);
    float r=Color.b*Color.b*8.;
    float power=Color.a;
    inverseVP=inverse(vp);
    lens=vec4(Position,r);
    if(clip.w<=.02||length(Position)<=r*1.15||r<=.001||power<=.001){
        gl_Position=vec4(2.,2.,0.,1.);uv=vec2(1.5);optical=vec4(0.);return;
    }
    vec2 center=clip.xy/clip.w;
    vec2 projected=abs(vec2(ProjMat[0][0],ProjMat[1][1]))*r/clip.w;
    // Conservative proxy rectangle for the entire optical field.
    vec2 extent=min(vec2(4.),projected*4.6);
    vec2 ndc=center+(Color.rg*2.-1.)*extent;
    gl_Position=vec4(ndc,0.,1.);
    uv=ndc*.5+.5;
    optical=vec4(center*.5+.5,projected.y*.5,power);
}
