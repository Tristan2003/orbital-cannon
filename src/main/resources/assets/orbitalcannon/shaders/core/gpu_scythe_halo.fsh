#version 330
#extension GL_ARB_separate_shader_objects : require
layout(location=0) in vec3 surface;
layout(location=1) in float along;
layout(location=2) flat in int material;
layout(location=3) flat in float phase;
layout(location=4) in vec3 radial;
layout(location=5) flat in vec4 tint;
layout(location=0) out vec4 fragColor;
void main(){
    vec3 V=length(surface)>1e-6?normalize(-surface):vec3(0.,0.,1.);
    float facing=abs(dot(normalize(radial),V));
    float fade=pow(clamp(facing,0.,1.),1.8);
    float ends=smoothstep(0.,.12,along)*(1.-smoothstep(.88,1.,along));
    float pulse=.68+.32*sin(phase*2.-along*15.);
    vec3 color=mix(vec3(.40,.07,1.),vec3(.10,.68,1.),.25+.20*sin(along*17.+phase));
    fragColor=vec4(color*tint.rgb,fade*ends*pulse*(material==3?.12:.16));
}
