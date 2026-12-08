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
        // Machined grip, banded shaft, and tapered end cap.
        width=(.83+.10*cos(54.*PI*t)+.18*pow(abs(sin(8.*PI*t)),10.))*smoothstep(0.,.015,t)*(1.-smoothstep(.985,1.,t));
    }else if(material==1){
        // Actual GPU blade silhouette: curved, serrated and tapered volume.
        float taper=pow(max(0.,1.-t),.58);
        float scallop=.89+.11*cos(t*PI*12.);
        width=(.08+1.05*taper)*scallop*(.96+.04*sin(phase+t*12.));
        width*=(1.-smoothstep(.985,1.,t));
    }else if(material==2){
        width=.9+.15*cos(t*PI*12.+phase);
    }else{
        width=sin(PI*t)*(.95+.08*sin(phase));
    }
    vec3 expanded=Position+d*UV0.y*width;
    vec4 view=ModelViewMat*vec4(expanded,1.);
    surface=view.xyz;
    radial=mat3(ModelViewMat)*d;
    tint=ColorModulator;
    gl_Position=ProjMat*view;
}
