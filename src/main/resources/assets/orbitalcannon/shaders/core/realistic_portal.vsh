#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform DynamicTransforms {mat4 ModelViewMat;mat4 TextureMat;vec4 ColorModulator;vec3 ModelOffset;};
layout(std140) uniform Projection {mat4 ProjMat;};
layout(location=0) in vec3 Position;
layout(location=1) in vec4 Color;
layout(location=0) out vec3 rayPoint;
layout(location=1) flat out vec4 portal;
layout(location=2) flat out vec2 params;
layout(location=3) out float fade;
void main(){
    gl_Position=ProjMat*ModelViewMat*vec4(Position,1.0);
    rayPoint=Position;portal=TextureMat[3];params=vec2(TextureMat[0][0],TextureMat[1][1]);fade=Color.a*ColorModulator.a;
}
