#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};
layout(std140) uniform Projection { mat4 ProjMat; };
layout(location=0) in vec3 Position;
layout(location=1) in vec4 Color;
layout(location=0) out vec4 vertexColor;
layout(location=1) out vec3 worldPos;
layout(location=2) flat out vec2 params;
void main(){
    gl_Position=ProjMat*ModelViewMat*vec4(Position,1.0);
    vertexColor=Color*ColorModulator;
    worldPos=Position+TextureMat[3].xyz;
    params=vec2(TextureMat[3].w,TextureMat[0][0]);
}
