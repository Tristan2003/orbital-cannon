#version 330
#extension GL_ARB_separate_shader_objects : require
layout(location=0) in vec3 surface;
layout(location=1) in float along;
layout(location=2) flat in int material;
layout(location=3) flat in float phase;
layout(location=4) in vec3 radial;
layout(location=5) flat in vec4 tint;
layout(location=0) out vec4 fragColor;
const float PI=3.14159265358979;
void main(){
    vec3 crossNormal=cross(dFdx(surface),dFdy(surface));
    vec3 N=length(crossNormal)>1e-9?normalize(crossNormal):normalize(radial);
    vec3 V=length(surface)>1e-6?normalize(-surface):vec3(0.,0.,1.);
    if(dot(N,V)<0.)N=-N;
    vec3 L=normalize(vec3(.45,.65,.9));
    float diffuse=max(0.,dot(N,L));
    float spec=pow(max(0.,dot(N,normalize(L+V))),26.);
    float rim=pow(1.-abs(dot(N,V)),2.);
    float t=along;
    float pulse=.5+.5*sin(phase*2.-t*30.);
    float bands=.5+.5*sin(PI*46.*t);
    float vein=pow(.5+.5*sin(t*62.+phase*3.+3.*sin(t*23.)),10.);
    vec3 metal=vec3(.025,.031,.051)*(.6+1.7*diffuse)+vec3(.60,.69,.85)*spec*.8;
    vec3 violet=vec3(.42,.035,1.);
    vec3 cyan=vec3(.04,.8,1.);
    vec3 rgb=metal;
    if(material==0){
        rgb+=vec3(.1,.12,.17)*pow(bands,12.)+violet*.24*pow(bands,26.)*(.35+pulse*.65);
    }else if(material==1){
        float energy=.35+.65*pulse;
        rgb=mix(metal,vec3(.11,.035,.19),.42);
        rgb+=violet*(.18+.55*vein)*energy+cyan*rim*.62;
        rgb+=vec3(.9,.85,1.)*pow(vein,4.)*.42;
        rgb+=vec3(.27,.33,.45)*rim*.2;
    }else if(material==2){
        rgb+=cyan*.75*pow(bands,10.)*(.5+.5*pulse)+violet*rim*.4;
    }else{
        rgb=violet*(.55+.4*pulse)+cyan*rim*.65+vec3(.8,.85,1.)*spec;
    }
    fragColor=vec4(clamp(rgb*tint.rgb,0.,1.),1.);
}
