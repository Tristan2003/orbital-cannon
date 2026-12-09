#version 330
#extension GL_ARB_separate_shader_objects : require
layout(location=0) in vec2 uv;
layout(location=1) flat in vec4 ink;
layout(location=0) out vec4 fragColor;
void main(){
    float d=abs(uv.y*2.-1.);
    float ends=smoothstep(0.,.18,uv.x)*(1.-smoothstep(.78,1.,uv.x));
    float phase=ink.a*6.2831853;
    float flow=.50+.50*sin(uv.x*24.-phase*3.);
    float filaments=.52+.48*sin(uv.x*43.+phase*2.);
    float soft=exp(-d*d*5.)*(1.-smoothstep(.78,1.,d));
    float hot=exp(-d*d*24.)*pow(flow,3.);
    float alpha=ends*soft*(.14+.20*flow*filaments);
    vec3 color=mix(ink.rgb,vec3(1.,.94,1.),hot*.65);
    fragColor=vec4(color,alpha);
}
