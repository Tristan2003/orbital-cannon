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
    float vein=pow(.5+.5*sin(t*38.+phase*2.+2.*sin(t*17.)),14.);
    // Broad, subtle material variation instead of high frequency transverse stripes.
    float grain=.5+.5*sin(t*13.+.6*sin(t*29.));
    vec3 silver=vec3(.81,.86,.96);
    vec3 metal=vec3(.035,.043,.059)*(.80+1.40*diffuse)+silver*(.09+.48*spec);
    metal*=.97+.06*grain;
    vec3 violet=vec3(.46,.035,1.);
    vec3 cyan=vec3(.035,.80,1.);
    float runeCell=fract(t*13.-phase/(2.*PI));
    float aa=max(fwidth(t*13.),.002);
    float glyph=(1.-smoothstep(.035,.035+aa,abs(runeCell-.22)))
               +(1.-smoothstep(.025,.025+aa,abs(runeCell-.68)));
    glyph=min(glyph,1.)*(1.-smoothstep(.10,.35,aa));
    vec3 rgb=metal;
    if(material==0){
        rgb+=silver*.08*pow(bands,15.)+violet*.26*glyph*(.45+.55*pulse);
    }else if(material==1){
        // Dark forged center with bright sharp bevel and narrow flowing veins.
        rgb=mix(metal,vec3(.04,.022,.075),.18);
        rgb+=violet*(.045+.24*vein)*(.55+.45*pulse);
        rgb+=silver*pow(rim,2.4)*.78+cyan*pow(rim,5.)*.24;
        rgb+=violet*.10*glyph;
    }else if(material==2){
        rgb=metal*.85+cyan*.58*pow(.5+.5*sin(PI*18.*t),12.)*(.6+.4*pulse)+violet*rim*.22;
    }else if(material==3){
        rgb=violet*(.54+.40*pulse)+cyan*rim*.65+silver*spec*.55;
    }else if(material==4){
        rgb=metal+silver*rim*.54+violet*(.08+.27*vein);
    }else if(material==5){
        rgb=metal+silver*rim*.35+cyan*.22*glyph;
    }else{
        rgb=mix(violet,vec3(.72,.64,1.),.32+.30*pulse)+cyan*rim*.80+silver*pow(vein,2.)*.38;
    }
    fragColor=vec4(clamp(rgb*tint.rgb,0.,1.),1.);
}
