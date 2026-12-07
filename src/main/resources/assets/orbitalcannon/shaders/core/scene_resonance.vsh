#version 330
// EVENT_HORIZON_STUDIO_ABI=21
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform DynamicTransforms {mat4 ModelViewMat;mat4 TextureMat;vec4 ColorModulator;vec3 ModelOffset;};
layout(std140) uniform Projection {mat4 ProjMat;};
layout(location=0) in vec3 Position;
layout(location=1) in vec4 Color;
layout(location=0) out vec2 uv;
layout(location=1) flat out mat4 inverseViewProjection;
layout(location=5) flat out vec4 timing;
layout(location=6) flat out vec4 shape;
layout(location=7) flat out vec3 target;
layout(location=8) flat out vec4 lensAnchor;
layout(location=9) flat out vec4 studio;
layout(location=10) flat out float secondaryBurial;
layout(location=11) flat out vec3 mainLensProjection;
layout(location=12) flat out vec4 optical;
layout(location=13) flat out vec4 projectionX;
layout(location=14) flat out vec4 projectionY;
layout(location=15) flat out vec4 projectionW;
float shakeEase(float x){x=clamp(x,0.,1.);return x*x*(3.-2.*x);}
// Affine cinematic view shake, computed only at fullscreen quad vertices.
// All colour/depth samples and reconstructed world rays share this UV.
// Never rotate the player, move the targeting ray, or change the camera state.
vec2 shakeView(vec2 xy,float age,float charge,vec3 center,float enabled,float fade){
    if(enabled<.5)return xy;
    float formation=charge==320.?240.:charge;
    float after=age-charge;
    float before=0.,impact=0.;
    if(age<formation){
        float build=shakeEase((age-40.)/100.);
        float convergence=shakeEase((age-formation*.86)/(formation*.14));
        before=build*(.22+.78*convergence)*shakeEase((formation-age)/8.);
    }else if(after>=0.&&after<60.){
        // Fast impact onset followed by a long, decaying rumble.
        impact=shakeEase(after/.65)*exp(-after/15.)*(1.-shakeEase((after-42.)/18.));
    }
    float dist=length(center);
    float range=1.-shakeEase((dist-20.)/180.);
    float a=(before*.37+impact)*range*clamp(fade,0.,1.);
    if(a<1e-6)return xy;
    float time=age/20.;
    // Multiple incommensurate frequencies; deterministic at any frame rate.
    vec2 motion=vec2(.62*sin(time*37.)+.38*sin(time*79.+1.7),
                     .64*cos(time*43.+.8)+.36*sin(time*91.));
    vec2 offset=a*vec2(.022,.028)*motion;
    float roll=a*.034*(.68*sin(time*29.)+.32*cos(time*61.));
    float c=cos(roll),s=sin(roll);
    float aspect=max(.1,abs(ProjMat[1][1]/max(abs(ProjMat[0][0]),1e-6)));
    vec2 screenAspect=vec2(aspect,1.);
    mat2 rotation=mat2(c,s,-s,c);
    // Exact corner bound for the rotated rectangle: modest dynamic
    // overscan avoids sampling clamped edges or exposing an unrendered strip.
    float bound=max(abs(c)+abs(s)/aspect,abs(c)+abs(s)*aspect);
    float scale=(1.-2.*max(abs(offset.x/aspect),abs(offset.y)))/max(1.,bound);
    return (rotation*((xy-.5)*screenAspect)*scale+offset)/screenAspect+.5;
}
void main(){
    gl_Position=vec4(Position.xy,0.0,1.0);
    uv=Position.xy*.5+.5;
    mat4 vp=ProjMat*ModelViewMat;
    inverseViewProjection=inverse(vp);
    // Rows needed for inexpensive fragment projection of moving fragment centres.
    projectionX=vec4(vp[0].x,vp[1].x,vp[2].x,vp[3].x);
    projectionY=vec4(vp[0].y,vp[1].y,vp[2].y,vp[3].y);
    projectionW=vec4(vp[0].w,vp[1].w,vp[2].w,vp[3].w);
    timing=TextureMat[0];timing.w*=Color.a*ColorModulator.a;
    shape=TextureMat[1];target=TextureMat[3].xyz;
    uv=shakeView(uv,timing.x,timing.y,target,ColorModulator.b,timing.w);
    studio=TextureMat[2];
    secondaryBurial=clamp(TextureMat[3].w-1.,0.,.9);
    vec4 clip=ProjMat*ModelViewMat*vec4(target,1.);
    lensAnchor=vec4(clip.w>0.001?clip.xy/clip.w*.5+.5:vec2(-10.),clamp(ColorModulator.r,0.,1.),clamp(ColorModulator.g,0.,1.));
    // Keep a fraction of the full lens radius during the final collapse.
    float animationAge=timing.x,animationCharge=timing.y;
    if(timing.y==320.){
        animationCharge=240.;
        animationAge=timing.x<240.?timing.x:timing.x<320.?240.:timing.x-80.;
    }
    float p=clamp(animationAge/max(1.,animationCharge),0.,1.);
    float late=smoothstep(.80,.98,p);
    float r=max(shape.y,timing.z*.65*late);
    vec3 center=target+vec3(0.,r*(1.-2.*studio.x),0.);
    vec4 lensClip=ProjMat*ModelViewMat*vec4(center,1.);
    mainLensProjection=lensClip.w>.01
        ?vec3(lensClip.xy/lensClip.w*.5+.5,abs(ProjMat[1][1])*r/(2.*lensClip.w))
        :vec3(-10.,-10.,0.);
    optical=vec4(clamp(ModelOffset.x,0.,1.),clamp(ModelOffset.y,1.2,4.),r,clamp(ModelOffset.z,0.,1.));
}
