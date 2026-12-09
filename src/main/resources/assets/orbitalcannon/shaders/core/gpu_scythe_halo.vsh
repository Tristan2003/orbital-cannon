#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};
layout(std140) uniform Projection { mat4 ProjMat; };
layout(location=0) in vec3 Position;
layout(location=1) in vec2 UV0;
layout(location=2) in vec4 Color;
layout(location=0) out vec3 surface;
layout(location=1) out float along;
layout(location=2) flat out int material;
layout(location=3) flat out float phase;
layout(location=4) out vec3 radial;
layout(location=5) flat out vec4 tint;
const float PI=3.14159265358979;
void main(){
    material=int(floor(UV0.x*.5));
    along=UV0.x-float(material*2);
    phase=Color.a*2.*PI;
    vec3 d=normalize(Color.rgb*2.-1.);
    float t=clamp(along,0.,1.);
    float width=1.;
    if(material==0){
        // Restrained machined grip, no accordion-like oscillations.
        float grip=.93+.035*cos(16.*PI*t)+.055*pow(abs(sin(6.*PI*t)),8.);
        float pommel=.45*exp(-pow((t-.075)*18.,2.));
        float neck=.30*exp(-pow((t-.92)*17.,2.));
        width=(grip+pommel+neck)*smoothstep(0.,.025,t)*(1.-smoothstep(.975,1.,t));
    }else if(material==1){
        // Stable silhouette, shallow bevel and continuously tapered point.
        // Keep in sync with GpuScytheDesign.bladeWidth for the edge rail.
        width=(1.02-.82*t+.16*sin(PI*t))*(1.-smoothstep(.90,1.,t));
    }else if(material==2){
        width=1.+.19*cos(t*PI*12.+phase*2.);
    }else if(material==3){
        // Angular crystal, not a smooth orb.
        width=max(0.,1.-abs(2.*t-1.))*(1.02+.09*sin(phase*2.));
    }else if(material==4){
        width=(.93-.70*t)*(1.-smoothstep(.91,1.,t))*(.93+.07*cos(8.*PI*t));
    }else if(material==5){
        width=.84+.10*cos(6.*PI*t+phase);
    }else{
        width=(.80+.12*sin(phase*2.+t*12.))*smoothstep(0.,.07,t)*(1.-smoothstep(.91,1.,t));
    }
    vec3 expanded=Position+d*UV0.y*width*1.9;
    vec4 view=ModelViewMat*vec4(expanded,1.);
    surface=view.xyz;
    radial=mat3(ModelViewMat)*d;
    tint=ColorModulator;
    gl_Position=ProjMat*view;
}
