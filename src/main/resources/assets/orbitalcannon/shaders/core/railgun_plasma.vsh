#version 330
#extension GL_ARB_separate_shader_objects : require

// Exact layouts of Minecraft 26.3 dynamictransforms.glsl and projection.glsl.
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};
layout(std140) uniform Projection { mat4 ProjMat; };

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 0) out vec4 vertexColor;
layout(location = 1) out vec3 plasmaPosition;
layout(location = 2) flat out vec3 plasmaParams;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = Color * ColorModulator;
    // Position is camera-relative. The dedicated draw's otherwise-unused TextureMat carries
    // camera coordinates modulo 256, a wrapped animation clock, quality and preview scale.
    // No global uniform changes, extra buffers, or new vertex format are required.
    plasmaPosition = (Position + TextureMat[3].xyz) * TextureMat[1][1];
    plasmaParams = vec3(TextureMat[3].w, TextureMat[0][0], TextureMat[1][1]);
}
