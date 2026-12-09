#version 330
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D SceneColor;
uniform sampler2D SceneDepth;
layout(location=0) in vec2 uv;
layout(location=1) flat in vec4 lens;
layout(location=2) flat in vec4 optical;
layout(location=3) flat in mat4 inverseVP;
layout(location=0) out vec4 fragColor;
vec3 unproject(vec2 xy,float d){
#ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    d=d*2.-1.;
#endif
    vec4 p=inverseVP*vec4(xy*2.-1.,d,1.);
    return p.xyz/(abs(p.w)>1e-7?p.w:(p.w<0.?-1e-7:1e-7));
}
bool behind(vec2 xy,vec3 axis,float plane){
    float depth=texture(SceneDepth,xy).r;
    // Reverse-Z clear depth represents the sky, which may be refracted.
    if(depth<=1e-7)return true;
    return dot(unproject(xy,depth),axis)>=plane;
}
void main(){
    if(optical.w<=.001||optical.z<=.00001)discard;
    float distanceToLens=length(lens.xyz);
    vec3 axis=lens.xyz/distanceToLens;
    vec3 ray=normalize(unproject(uv,1.));
    float along=dot(ray,lens.xyz);
    if(along<=0.)discard;
    float miss=length(lens.xyz-ray*along)/lens.w;
    // Leave the dark core and its immediate rim untouched; bound the outer field.
    float inner=smoothstep(1.08,1.32,miss);
    float outer=1.-smoothstep(2.05,3.4,miss);
    float profile=inner*outer/pow(max(1.,miss),.75);
    if(profile<=.001||!behind(uv,axis,distanceToLens))discard;
    vec2 aspect=vec2(float(textureSize(SceneColor,0).x)/float(textureSize(SceneColor,0).y),1.);
    vec2 delta=(uv-optical.xy)*aspect;
    float radial=length(delta);
    if(radial<=.00001)discard;
    // Backward-map light rays toward the mass; don't pull the dark sphere
    // or bright inner rim into the warped background.
    float amount=min(min(.10,optical.z*1.8*optical.w*profile),radial*.38);
    amount=min(amount,max(0.,radial-optical.z*1.12));
    if(amount<=.00001)discard;
    vec2 sampleUV=uv-delta/radial/aspect*amount;
    if(any(lessThan(sampleUV,vec2(.001)))||any(greaterThan(sampleUV,vec2(.999))))discard;
    if(!behind(sampleUV,axis,distanceToLens))discard;
    // Preserve destination depth and source color. Overlapping proxies blend
    // bounded shifts from the same immutable snapshot, never recursive feedback.
    vec3 color=texture(SceneColor,sampleUV).rgb;
    fragColor=vec4(color,clamp(inner*outer*optical.w*1.35,0.,.95));
}
