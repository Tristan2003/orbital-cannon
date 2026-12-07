#version 330
// EVENT_HORIZON_STUDIO_ABI=5
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D SceneColor;
uniform sampler2D SceneDepth;
layout(location=0) in vec2 uv;
layout(location=1) flat in mat4 inverseViewProjection;
layout(location=5) flat in vec4 timing;
layout(location=6) flat in vec4 shape;
layout(location=7) flat in vec3 target;
layout(location=8) flat in vec2 lensAnchor;
layout(location=9) flat in vec4 studio;
layout(location=10) flat in float secondaryBurial;
layout(location=0) out vec4 fragColor;
const vec3 COLD=vec3(.87,.94,.96);
const vec3 WHITE=vec3(.96,.99,1.);
float sat(float x){return clamp(x,0.,1.);}
float eased(float x){x=sat(x);return x*x*(3.-2.*x);}
float bump(float x,float w){float q=x/max(w,.001);return exp(-q*q);}
vec3 unproject(vec2 xy,float d){
    #ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    d=d*2.-1.;
    #endif
    vec4 p=inverseViewProjection*vec4(xy*2.-1.,d,1.);
    return p.xyz/(abs(p.w)>1e-7?p.w:(p.w<0.?-1e-7:1e-7));
}
// Analytic ray/sphere intersection; geometry is visible only before the sampled scene surface.
float sphereEntry(vec3 ray,vec3 center,float r){
    float b=dot(ray,center),disc=b*b-dot(center,center)+r*r;
    if(disc<0.||b<=0.)return 1e20;
    float root=sqrt(max(0.,disc));float near=b-root,far=b+root;
    return near>0.?near:(far>0.?far:1e20);
}
// Intersect the exposed part of the secondary sphere only. The cut plane
// is the strike surface; actual world geometry is still tested by SceneDepth.
float exposedSphereEntry(vec3 ray,vec3 center,float r,float groundY){
    float b=dot(ray,center),disc=b*b-dot(center,center)+r*r;
    if(disc<0.)return 1e20;
    float root=sqrt(max(0.,disc));
    float lo=max(0.,b-root),hi=b+root;
    if(abs(ray.y)<1e-7){if(groundY>0.)return 1e20;}
    else if(ray.y>0.)lo=max(lo,groundY/ray.y);
    else hi=min(hi,groundY/ray.y);
    return hi>=lo&&hi>0.?max(lo,1e-5):1e20;
}
// Analytic finite vertical cylinder, clipped against the visible scene depth.
// The interval includes the flat end caps; parallel rays use the slab alone.
float columnPath(vec3 ray,vec3 center,float radius,float low,float high,float limit){
    vec2 o=-center.xz, d=ray.xz;
    float a=dot(d,d), b=dot(o,d), c=dot(o,o)-radius*radius;
    float lo=0., hi=limit;
    if(a<1e-9){if(c>0.)return 0.;}
    else {
        float disc=b*b-a*c;
        if(disc<0.)return 0.;
        float root=sqrt(max(disc,0.));
        lo=max(lo,(-b-root)/a);hi=min(hi,(-b+root)/a);
    }
    if(abs(ray.y)<1e-7){if(0.<low||0.>high)return 0.;}
    else {
        float t0=low/ray.y,t1=high/ray.y;
        lo=max(lo,min(t0,t1));hi=min(hi,max(t0,t1));
    }
    return max(0.,hi-lo);
}
// Time is measured in ticks. Full-height discharge starts at impact.
float discharge(float after){
    return after<0.?0.:(1.-eased((after-14.)/14.));
}
void main(){
    vec3 baseColor=texture(SceneColor,uv).rgb;
    vec3 original=baseColor;
    float depth=texture(SceneDepth,uv).r;
    float age=timing.x,charge=max(1.,timing.y),height=timing.z,fade=sat(timing.w);
    float p=sat(age/charge),after=age-charge;
    float strike=discharge(after);
    // Old test harnesses / zero-filled metadata use the established V2.5.6 defaults.
    vec4 preset=studio.z>=1.?studio:vec4(.5,5.,9.,1.);
    // Minecraft 26.3 uses reverse depth: clear value 0, near 1.
    vec3 ray=normalize(unproject(uv,1.));
    bool surface=depth>0.0000001;
    vec3 hit=surface?unproject(uv,depth):ray*100000.;
    float sceneDistance=surface?max(0.,dot(hit,ray)):1e20;
    // Bounded, target-relative refraction. Warp colour AND depth together, only on
    // nearby world surfaces. Foreground objects outside the field remain undistorted.
    vec3 initialLocal=hit-target;
    float initialDist=length(initialLocal);
    float collapse=bump(after-5.,22.);
    float field=eased((p-.15)/.35)*(1.-eased((after-32.)/82.));
    vec2 aspect=vec2(float(textureSize(SceneColor,0).x)/float(textureSize(SceneColor,0).y),1.);
    vec2 delta=(uv-lensAnchor)*aspect;
    float radial=length(delta);
    float mask=(1.-smoothstep(58.,165.,initialDist))*smoothstep(.015,.075,radial)*(1.-smoothstep(.28,.68,radial));
    float amplitude=fade*field*mask*(.0025+.012*collapse+.009*strike)*shape.w;
    vec2 shift=delta/max(radial,.001)/aspect*amplitude*(.55+.45*sin(initialDist*.105-age*.105));
    vec2 warpedUV=clamp(uv+shift,vec2(.001),vec2(.999));
    if(surface && mask>0. && field>0. && fade>0.){
        float warpedDepth=texture(SceneDepth,warpedUV).r;
        if(warpedDepth>0.0000001){
            vec3 warpedHit=unproject(warpedUV,warpedDepth);
            // Reject depth discontinuities to avoid pulling unrelated foreground into the field.
            if(abs(length(warpedHit)-length(hit))<max(3.,length(hit)*.08)){
                hit=warpedHit;
                original=texture(SceneColor,warpedUV).rgb;
            }
        }
    }
    vec3 local=hit-target;
    float dist=length(vec3(local.x,local.y*.62,local.z));
    float luma=dot(original,vec3(.2126,.7152,.0722));
    vec3 tangent=cross(dFdx(hit),dFdy(hit));
    float normalLength=length(tangent);
    vec3 normal=normalLength>1e-6?tangent/normalLength:vec3(0.,1.,0.);
    float relief=.64+.36*abs(dot(normal,normalize(vec3(.25,.94,.23))));
    vec3 scene=vec3(0.);
    if(surface){
        // Coherent world-space deformation, not repeated perfectly circular stripes.
        // Keep visible material response and surface relief instead of painting white rings.
        float rise=eased((p-.035)/.20);
        float residual=1.-.82*eased((after-75.)/445.);
        float envelope=rise*residual;
        float reach=28.+185.*eased(p);
        float zone=1.-smoothstep(reach*.64,reach,dist);
        float phase=atan(local.z,local.x+.0001);
        float warp=2.4*sin(phase*3.+dist*.031-age*.012)
                  +1.25*sin(phase*7.-dist*.054+age*.017)
                  +.75*sin(local.x*.13+local.z*.09);
        float warped=dist+warp;
        float spacing=14.5;
        float coordinate=warped/spacing-p*1.55-max(after,0.)*.007;
        float ringDistance=abs(fract(coordinate+.5)-.5)*spacing;
        float aa=clamp(fwidth(dist),.06,1.6);
        float textureMod=.74+.16*sin(phase*5.+dist*.075)+.10*cos(local.x*.17-local.z*.12);
        float bands=bump(ringDistance,.64+aa*.52)*zone*textureMod;
        float broad=bump(ringDistance,2.0+aa*.7)*zone;
        float center=exp(-dist/38.)*envelope;
        float wave=0.;
        if(after>=0.){
            for(int i=0;i<3;i++){
                float k=(after-float(i)*13.)/(88.+float(i)*22.);
                if(k>=0.&&k<=1.){
                    float r=4.+(145.+float(i)*24.)*eased(k);
                    wave+=bump(warped-r,2.1+aa+2.0*k)*(1.-eased(k))*(1.-float(i)*.22)*eased(k*12.);
                }
            }
        }
        float light=envelope*(.92*bands+.16*broad+.023*zone)+wave*.83;
        vec3 material=mix(vec3(luma),original,.24);
        scene=COLD*(.10+1.10*material)*light*relief;
        scene+=WHITE*bands*.39*envelope + COLD*(broad*.022*envelope + center*.012 + wave*.25);
        // A small residual glow holds the crater in view throughout the extended blackout.
        scene+=COLD*(.009+.035*luma)*zone*rise*(1.-eased((after-150.)/410.));
        // A single local impact flare and a softer sustained wash, not repeated screen flashes.
        float flash=eased((after+1.)/3.)*(1.-eased((after-3.)/17.));
        float groundReach=exp(-dist*dist/4200.);
        scene+=WHITE*groundReach*(.88*flash+.30*strike)*(.55+.45*luma);
        scene+=WHITE*wave*.55;
    }
    // Ground-level centre: only the exposed hemisphere may be drawn.
    // Test the actual ray intersection, not the front of a bounding box.
    float opening=shape.x*(1.-eased((after+2.)/4.)),radius=max(.01,shape.y);
    vec3 mainCenter=target+vec3(0.,radius*(1.-2.*preset.x),0.);
    float mainEntry=1e20;
    bool opaqueCore=false;
    if(opening>.002){
        float along=dot(ray,mainCenter);
        if(along>0.){
            float miss=length(mainCenter-ray*along)/radius;
            float entry=sphereEntry(ray,mainCenter,radius);
            float a=max(.003,min(.035,fwidth(miss)));
            if(entry<sceneDistance && entry<1e19 && ray.y*entry>=target.y){
                mainEntry=entry;
                opaqueCore=true;
                scene=vec3(0.);
            }
            // The outer rim uses the tangent point, clipped to the ground and
            // the actual scene depth; no glow projected through foreground blocks.
            if(miss>=1. && along<sceneDistance && ray.y*along>=target.y){
                float rim=bump(miss-1.004,.009+a*.65);
                float halo=exp(-max(0.,miss-1.)*18.);
                scene+=(WHITE*rim + COLD*halo*.012)*preset.w;
            }
        }
    }
    // Six smaller void fragments sit near the ground, orbit the huge ground orb faster and faster,
    // then collapse magnetically into the centre before the main detonation.
    if(p>.52 && after<2.2){
        float nearest=sceneDistance;
        nearest=min(nearest,mainEntry);
        float best=nearest;
        vec3 fragmentColor=scene;
        float fragmentMix=0.;
        vec3 fragmentGlow=vec3(0.);
        float orbitIn=eased((p-.52)/.09);
        float collapse=eased((p-.86)/.12);
        float vanish=1.-eased((after+.02)/.30);
        float elapsed=max(0.,p-.52), span=.46;
        float q=min(elapsed,span);
        float spin=.035*charge*(q+(preset.z-1.)*q*q*q/(3.*span*span)+preset.z*max(0.,elapsed-span));
        for(int i=0;i<6;i++){
            float fi=float(i);
            float phase=fi*1.04719755;
            float theta=phase+spin;
            // shape.z carries the configurable horizontal edge gap (blocks).
            // The original smooth inward collapse still ends at the main centre.
            float gap=studio.z>=1.?clamp(shape.z,0.,100.):1.;
            float radial=mix(radius+preset.y+gap,0.,collapse);
            float r=max(.1,preset.y*(1.-.25*collapse));
            // Percentage of diameter beneath the target plane; 50% means centre on plane.
            float altitude=r*(1.-2.*secondaryBurial);
            vec3 center=target+vec3(cos(theta)*radial,altitude,sin(theta)*radial);
            float visibility=orbitIn*vanish;
            if(visibility<.002)continue;
            float along=dot(ray,center);
            if(along<=0.)continue;
            float miss=length(center-ray*along)/r;
            float entry=exposedSphereEntry(ray,center,r,target.y);
            if(entry<best){
                best=entry;fragmentColor=vec3(0.);fragmentMix=1.;opaqueCore=true;
            }
            if(miss>=1. && along<nearest && ray.y*along>=target.y){
                float rim=bump(miss-1.012,max(.028,min(.3,fwidth(miss)*.65)));
                float fringe=exp(-max(0.,miss-1.)*10.)*smoothstep(.99,1.02,miss);
                fragmentGlow+=visibility*(WHITE*rim+COLD*fringe*.025)*preset.w;
            }
            // short light shafts spawning each orb from the ground during the early orbit stage
            float beamPhase=visibility*(1.-eased((p-.68)/.12));
            if(beamPhase>.002 && altitude>.001){
                float shaft=columnPath(ray,vec3(center.x,0.,center.z),.50,target.y,target.y+altitude,sceneDistance);
                fragmentGlow+=WHITE*(1.-exp(-shaft*.35))*beamPhase*.28;
            }
        }
        scene=mix(scene,fragmentColor,fragmentMix)+(opaqueCore?vec3(0.):fragmentGlow);
    }
    // A world-anchored, finite analytic cylinder: no sprites or screen-space beam.
    // The core fills the eight-block-radius excavation footprint.
    if(strike>0.){
        vec3 axis=vec3(target.x,0.,target.z);
        float top=target.y+max(1024.,height);
        float path=columnPath(ray,axis,8.,target.y,top,sceneDistance);
        float halo=columnPath(ray,axis,10.5,target.y,top,sceneDistance);
        float core=1.-exp(-path*2.4);
        float fringe=(1.-exp(-halo*.12))*.16;
        scene=mix(scene,vec3(1.),core*strike);
        scene+=WHITE*fringe*strike*(1.-core);
        scene+=WHITE*exp(-dist*dist/1600.)*strike*.35;
    }
    // A depth-occluded atmospheric pressure shell gives the impact a sense of scale.
    if(after>=0.&&after<36.){
        float k=eased(after/36.);
        float r=4.+128.*k;
        vec3 center=target+vec3(0.,-r*.18,0.);
        float entry=sphereEntry(ray,center,r);
        if(entry<sceneDistance){
            vec3 q=ray*entry-center;
            float above=smoothstep(0.,r*.12,q.y-r*.18);
            float grazing=1.-abs(dot(normalize(q),ray));
            scene+=WHITE*pow(sat(grazing),3.)*above*.28*(1.-k)*eased(after/4.);
        }
    }
    // During the final sliver of recovery, alpha blend with the actual late frame
    // so the normal HUD/hand returns smoothly without modifying user settings.
    float coverage=eased(fade/.075);
    fragColor=vec4(mix(baseColor,clamp(scene,0.,1.),opaqueCore?1.:fade),opaqueCore?1.:coverage);
}
