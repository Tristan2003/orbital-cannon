#version 330
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D SceneDepth;
layout(location=0) in vec2 uv;
layout(location=1) flat in vec4 field;
layout(location=2) flat in vec4 params;
layout(location=3) flat in mat4 inverseVP;
layout(location=0) out vec4 fragColor;
const vec3 ICE=vec3(.25,.74,1.),VIOLET=vec3(.47,.29,1.),WHITE=vec3(.95,.99,1.);
vec3 unproject(vec2 xy,float d){
#ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    d=d*2.-1.;
#endif
    vec4 p=inverseVP*vec4(xy*2.-1.,d,1.);
    return p.xyz/(abs(p.w)>1e-7?p.w:(p.w<0.?-1e-7:1e-7));
}
float sat(float t){return clamp(t,0.,1.);}
vec2 sphereSpan(vec3 ray,vec3 c,float r){
    float b=dot(ray,c),disc=b*b-dot(c,c)+r*r;
    if(disc<0.)return vec2(1.,-1.);
    float q=sqrt(max(0.,disc));return vec2(b-q,b+q);
}
vec2 cylinder(vec3 ray,vec3 c,float r,float halfHeight,float limit){
    vec2 o=-c.xz,d=ray.xz;
    float a=dot(d,d),b=dot(o,d),k=dot(o,o)-r*r;
    vec2 span=vec2(0.,limit);
    if(a<1e-8){if(k>0.)return vec2(1.,-1.);}
    else{
        float disc=b*b-a*k;
        if(disc<0.)return vec2(1.,-1.);
        float root=sqrt(max(0.,disc));
        span=vec2(max(span.x,(-b-root)/a),min(span.y,(-b+root)/a));
    }
    if(abs(ray.y)<1e-7){if(abs(c.y)>halfHeight)return vec2(1.,-1.);}
    else{
        float t0=(c.y-halfHeight)/ray.y,t1=(c.y+halfHeight)/ray.y;
        span=vec2(max(span.x,min(t0,t1)),min(span.y,max(t0,t1)));
    }
    return span;
}
float path(vec2 span,float limit){return max(0.,min(span.y,limit)-max(span.x,0.));}
vec3 shaft(vec3 ray,vec3 c,float h,float limit,float time,int n){
    vec2 span=cylinder(ray,c,2.35,h,limit);
    if(span.y<=span.x)return vec3(0.);
    float stepSize=(span.y-span.x)/float(n);
    float core=0.,plasma=0.,halo=0.;
    for(int i=0;i<20;i++){
        if(i>=n)break;
        vec3 q=ray*(span.x+(float(i)+.5)*stepSize)-c;
        float r=length(q.xz),a=atan(q.z,q.x+.00001);
        float spiral=.5+.5*sin(a*3.+q.y*2.8+time*18.+sin(q.y*.9+time*6.)*1.1);
        float flicker=.6+.4*sin(q.y*4.+time*24.);
        plasma+=exp(-pow((r-.60)/.31,2.))*(.24+.76*pow(spiral,4.))*flicker;
        halo+=exp(-r*r*.95)*(.7+.3*sin(q.y*.8+time*9.));
    }
    // Analytic central cylinder prevents missing the narrow core with finite sampling.
    core=path(cylinder(ray,c,.27,h,limit),limit);
    return WHITE*(1.-exp(-core*3.2))*.85+ICE*(1.-exp(-plasma*stepSize*1.2))*.65
        +VIOLET*(1.-exp(-halo*stepSize*.15))*.38;
}
float diskPart(vec3 ray,vec3 c,vec2 span,float r,float time,int n){
    if(span.y<=span.x)return 0.;
    float sum=0.,stepSize=(span.y-span.x)/float(n);
    for(int i=0;i<20;i++){
        if(i>=n)break;
        vec3 q=(ray*(span.x+(float(i)+.5)*stepSize)-c)/r;
        float rho=length(q.xz),theta=atan(q.z,q.x+.00001);
        float u=sat((rho-1.05)/1.65);
        float edge=smoothstep(1.04,1.16,rho)*(1.-smoothstep(2.35,2.7,rho));
        float a=theta-time*2.5*pow(max(rho,1.),-1.5);
        float arms=pow(.5+.5*sin(a*5.+u*16.+sin(a*3.)*1.4),5.);
        float fine=pow(.5+.5*sin(a*13.+u*38.),8.);
        sum+=edge*exp(-abs(q.y)*18.)*(.14+.58*exp(-u*5.)+.65*arms+.22*fine);
    }
    return sum*stepSize/max(.02,r);
}
vec3 orb(vec3 ray,vec3 c,float r,float limit,float time,int n){
    // Match the mesh's dark silhouette. Far disk emission cannot show through it.
    vec2 core=sphereSpan(ray,c,r*.80);
    if(core.y>max(0.,core.x)&&core.x>0.)limit=min(limit,core.x);
    vec2 outer=cylinder(ray,c,r*2.7,r*.12,limit);
    vec2 hole=cylinder(ray,c,r*1.05,r*.12,limit);
    float disk=0.;
    if(hole.y>hole.x){
        disk=diskPart(ray,c,vec2(outer.x,min(outer.y,hole.x)),r,time,n)
            +diskPart(ray,c,vec2(max(outer.x,hole.y),outer.y),r,time,n);
    }else disk=diskPart(ray,c,outer,r,time,n);
    float jet=0.;
    for(int signY=-1;signY<=1;signY+=2){
        vec3 j=c+vec3(0.,float(signY)*r*2.7,0.);
        vec2 span=cylinder(ray,j,r*.52,r*1.65,limit);
        if(span.y<=span.x)continue;
        float stepSize=(span.y-span.x)/float(n);
        for(int i=0;i<20;i++){
            if(i>=n)break;
            vec3 q=(ray*(span.x+(float(i)+.5)*stepSize)-c)/r;
            float altitude=abs(q.y),u=sat((altitude-1.05)/3.3),rad=length(q.xz);
            float width=.14+.24*u;
            float pulse=.45+.55*pow(.5+.5*sin(altitude*9.-time*15.),3.);
            jet+=exp(-pow(rad/max(.03,width),2.))*(1.-u)*pulse*stepSize/max(.02,r);
        }
    }
    return mix(ICE,WHITE,.55)*(1.-exp(-disk*2.4))*.90+VIOLET*(1.-exp(-jet*1.8))*.55;
}
vec3 shell(vec3 ray,vec3 c,float r,float limit,float time){
    float width=min(.65,max(.12,r*.065));
    float outer=path(sphereSpan(ray,c,r+width),limit);
    float inner=path(sphereSpan(ray,c,max(.01,r-width)),limit);
    float thickness=max(0.,outer-inner);
    float f=1.-exp(-thickness/max(.08,width)*.25);
    return mix(ICE,WHITE,smoothstep(.22,.85,f))*f*.55;
}
void main(){
    if(params.y<=.001||field.w<=.001)discard;
    vec3 ray=normalize(unproject(uv,1.));
    float d=texture(SceneDepth,uv).r;
    float limit=d>1e-7?length(unproject(uv,d)):10000.;
    int n=params.w<1.5?6:params.w<2.5?10:params.w<3.5?14:20;
    int kind=int(round(params.x));
    vec3 light=kind==0?shaft(ray,field.xyz,field.w,limit,params.z,n):
        kind==1?orb(ray,field.xyz,field.w,limit,params.z,n):shell(ray,field.xyz,field.w,limit,params.z);
    light*=params.y;
    if(max(light.r,max(light.g,light.b))<.001)discard;
    // Premultiplied additive radiance; existing scene and HUD are untouched.
    fragColor=vec4(clamp(light,0.,1.),1.);
}
