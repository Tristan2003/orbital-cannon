#version 330
#extension GL_ARB_separate_shader_objects : require
layout(location=0) in vec3 rayPoint;
layout(location=1) flat in vec4 portal;
layout(location=2) flat in vec2 params;
layout(location=3) in float fade;
layout(location=0) out vec4 fragColor;
const float PI=3.14159265;
float hash(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);} 
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+vec2(1,1)),f.x),f.y);} 
float fbm(vec2 p){float s=.55*noise(p);p=p*2.02+7.;s+=.27*noise(p);if(params.y>=2.)s+=.12*noise(p*2.03);if(params.y>=3.)s+=.06*noise(p*4.01);return s;} 
vec3 cold(float x){return mix(vec3(.63,.84,.95),vec3(1.,1.,.98),smoothstep(.55,1.,x));}
void main(){
    vec3 C=portal.xyz;float R=max(.01,portal.w);vec3 ray=normalize(rayPoint);float along=dot(C,ray);
    if(along<=0.) discard;
    vec3 miss=ray*along-C;float b=length(miss)/R;float aa=max(fwidth(b),.002);float t=params.x;

    // Large dark core with only a very thin luminous edge.
    float outside=smoothstep(1.-aa,1.+aa,b);
    float ring=exp(-pow((b-1.015)/max(.015,aa*.75),2.0));
    float halo=exp(-max(0.,b-1.02)*5.4);
    vec3 radiance=cold(.85)*ring*1.25 + vec3(.72,.90,1.)*halo*.08;

    // Thin turbulent accretion band projected in world XZ.
    if(abs(ray.y)>.0001){
        float hit=C.y/ray.y;
        if(hit>0.){
            vec3 q=(ray*hit-C)/R;
            float rad=length(q.xz);
            float phi=atan(q.z,q.x);
            float band=smoothstep(1.05,1.18,rad)*(1.-smoothstep(1.42,1.78,rad));
            vec2 uv=vec2(phi*1.6,rad*5.4)+vec2(t*.05,-t*.03);
            float turbulent=fbm(vec2(cos(phi),sin(phi))*4.0+vec2(rad*6.0,-rad*4.2)+uv);
            float streak=.55+.45*sin(rad*22.0+turbulent*6.0+t*.7+phi*2.5);
            float front=1.;
            if(b<1.){
                float nearest=along-R*sqrt(max(0.,1.-b*b));
                front=1.-smoothstep(nearest-R*.02,nearest+R*.02,hit);
            }
            radiance+=cold(.35+.65*turbulent)*band*(.14+.36*turbulent)*streak*front;
        }
    }

    // Faint far-side cyan arc for depth.
    float arc=exp(-pow((b-1.10)/(.05+aa),2.))*outside;
    float asym=.35+.65*max(0.,miss.y/max(length(miss),.001));
    radiance+=vec3(.70,.90,1.)*arc*asym*.18;

    radiance=1.-exp(-radiance*1.8);
    // The center remains dark; only emissive rim and disk contribute.
    float alpha=fade*clamp(ring*1.25 + halo*.16 + arc*.15,0.,1.);
    fragColor=vec4(radiance,alpha);
}
