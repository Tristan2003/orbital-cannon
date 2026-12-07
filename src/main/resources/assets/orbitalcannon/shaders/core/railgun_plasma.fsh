#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec4 vertexColor;
layout(location = 1) in vec3 plasmaPosition;
layout(location = 2) flat in vec3 plasmaParams;
layout(location = 0) out vec4 fragColor;

// Tileable world-space value noise. Each octave repeats at a multiple of the 256-block
// camera anchor, so camera motion and wraparound do not cause screen-space swimming.
float hash3(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}
float valueNoise(vec3 p, float period) {
    vec3 i = floor(p), f = fract(p);
    f = f*f*(3.0-2.0*f);
    vec3 a = mod(i, period), b = mod(i+1.0, period);
    float x00 = mix(hash3(a), hash3(vec3(b.x,a.y,a.z)), f.x);
    float x10 = mix(hash3(vec3(a.x,b.y,a.z)), hash3(vec3(b.x,b.y,a.z)), f.x);
    float x01 = mix(hash3(vec3(a.x,a.y,b.z)), hash3(vec3(b.x,a.y,b.z)), f.x);
    float x11 = mix(hash3(vec3(a.x,b.y,b.z)), hash3(b), f.x);
    return mix(mix(x00,x10,f.y), mix(x01,x11,f.y), f.z);
}
float bands(float phase, float width) {
    float d = abs(fract(phase)-0.5);
    float aa = max(fwidth(phase),0.001);
    return (1.0-smoothstep(width,width+aa,d)) * (1.0-smoothstep(0.25,0.65,aa));
}
void main() {
    vec4 c = vertexColor;
    if (c.a <= 0.0) discard;
    float t = plasmaParams.x;
    float quality = plasmaParams.y;
    float scale = plasmaParams.z;
    vec3 p = plasmaPosition;
    // Keep amber targeting marks clear, and keep the white-hot core nearly solid.
    float cold = smoothstep(0.12,0.65,max(c.r,c.b)-c.g);
    float whiteCore = smoothstep(0.55,0.96,min(c.r,min(c.g,c.b)));
    // Positive advection along Y produces downward-moving plasma patterns.
    // An animation period of 256 seconds and integral advection rates match the tile periods.
    vec3 q = p*0.25 + vec3(0.0,t*2.0,0.0)*scale;
    float slow = valueNoise(q,64.0*scale);
    float fine = slow;
    if (quality >= 2.0) fine = valueNoise(p*0.5+vec3(t,t*4.0,-t)*scale,128.0*scale);
    float turbulence = mix(slow,fine,0.46);
    if (quality >= 3.0) {
        float detail = valueNoise(p+vec3(-t*2.0,t*8.0,t*2.0)*scale,256.0*scale);
        turbulence = mix(turbulence,detail,0.26);
    }
    if (quality >= 4.0) {
        float detail = valueNoise(p*2.0+vec3(t*4.0,t*16.0,-t*4.0)*scale,512.0*scale);
        turbulence = mix(turbulence,detail,0.18);
    }
    float compression = bands((p.x+p.z)*0.0625+t*1.0+0.45*slow,0.075);
    float filament = pow(max(0.0,1.0-abs(2.0*turbulence-1.0)),7.0);
    float plasma = 0.58+0.68*turbulence+0.36*compression+0.48*filament;
    float gain = mix(1.0,plasma,cold*(1.0-whiteCore));
    vec3 rgb = mix(c.rgb,vec3(0.96,0.28,0.82),cold*filament*0.34);
    // SRC_ALPHA, ONE pipeline: leave RGB unpremultiplied, and keep the CPU fade envelope.
    fragColor = vec4(clamp(rgb*gain,0.0,1.0),c.a*mix(1.0,clamp(0.40+0.60*turbulence+0.35*compression+0.30*filament,0.0,1.0),cold));
}
