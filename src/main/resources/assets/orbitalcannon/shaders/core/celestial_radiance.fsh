#version 330
#extension GL_ARB_separate_shader_objects : require
layout(location=0) in vec4 vertexColor;
layout(location=1) in vec3 worldPos;
layout(location=2) flat in vec2 params;
layout(location=0) out vec4 fragColor;
// Periodic world-space turbulence keeps the effect anchored during camera motion.
float hash(vec3 p){
    p=fract(p*vec3(.1031,.1030,.0973));p+=dot(p,p.yxz+33.33);
    return fract((p.x+p.y)*p.z);
}
float noise3(vec3 p,float period){
    vec3 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);
    vec3 a=mod(i,period),b=mod(i+1.,period);
    float x0=mix(hash(a),hash(vec3(b.x,a.y,a.z)),f.x);
    float x1=mix(hash(vec3(a.x,b.y,a.z)),hash(vec3(b.x,b.y,a.z)),f.x);
    float x2=mix(hash(vec3(a.x,a.y,b.z)),hash(vec3(b.x,a.y,b.z)),f.x);
    float x3=mix(hash(vec3(a.x,b.y,b.z)),hash(b),f.x);
    return mix(mix(x0,x1,f.y),mix(x2,x3,f.y),f.z);
}
void main(){
    vec4 c=vertexColor;
    if(c.a<=0.)discard;
    float t=params.x;
    vec3 p=worldPos;
    float n=noise3(p*.5+vec3(0.,t*4.,0.),128.);
    if(params.y>=2.)n=mix(n,noise3(p+vec3(t*2.,t*8.,-t*2.),256.),.42);
    if(params.y>=3.)n=mix(n,noise3(p*2.+vec3(-t*4.,t*16.,t*4.),512.),.23);
    float phase=(p.y*.125+(p.x+p.z)*.0625+t*2.+n*.55);
    float edge=abs(fract(phase)-.5);
    float aa=max(fwidth(phase),.005);
    float pulse=(1.-smoothstep(.07,.07+aa,edge))*(1.-smoothstep(.25,.65,aa));
    float strands=pow(clamp(1.-abs(2.*n-1.),0.,1.),6.);
    float whiteCore=smoothstep(.62,.94,min(c.r,min(c.g,c.b)));
    float plasma=.58+.45*n+.32*strands+.28*pulse;
    vec3 rgb=mix(c.rgb,vec3(.58,.45,1.),(1.-whiteCore)*strands*.28);
    rgb=mix(rgb*plasma,c.rgb,whiteCore*.90);
    // Alpha envelope is retained; no post-processing or scene-color sampling.
    float alpha=c.a*mix(clamp(.48+.42*n+.20*pulse+.18*strands,0.,1.),1.,whiteCore);
    fragColor=vec4(clamp(rgb,0.,1.),alpha);
}
