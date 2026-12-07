#version 330
// EVENT_HORIZON_STUDIO_ABI=6
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform DynamicTransforms {mat4 ModelViewMat;mat4 TextureMat;vec4 ColorModulator;vec3 ModelOffset;};
layout(std140) uniform Projection {mat4 ProjMat;};
layout(location=0) in vec3 Position;
layout(location=1) in vec4 Color;
layout(location=0) out vec2 uv;
layout(location=1) flat out mat4 inverseViewProjection;
layout(location=5) flat out vec4 timing;
layout(location=6) flat out vec4 shape;
layout(location=7) flat out vec3 target;
layout(location=8) flat out vec2 lensAnchor;
layout(location=9) flat out vec4 studio;
layout(location=10) flat out float secondaryBurial;
void main(){
    gl_Position=vec4(Position.xy,0.0,1.0);
    uv=Position.xy*.5+.5;
    inverseViewProjection=inverse(ProjMat*ModelViewMat);
    timing=TextureMat[0];timing.w*=Color.a*ColorModulator.a;
    shape=TextureMat[1];target=TextureMat[3].xyz;
    studio=TextureMat[2];
    secondaryBurial=clamp(TextureMat[3].w-1.,0.,.9);
    vec4 clip=ProjMat*ModelViewMat*vec4(target,1.);
    lensAnchor=clip.w>0.001?clip.xy/clip.w*.5+.5:vec2(-10.);
}
