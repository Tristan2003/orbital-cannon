#version 330
// EVENT_HORIZON_STUDIO_ABI=10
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
layout(location=11) flat in vec3 mainLensProjection;
layout(location=12) flat in vec4 optical;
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
// Six impacts 20 ticks apart. This matches SecondaryOrbSequence.java.
float orbArrival(int i){return 80.+float(i)*20.;}
float orbSpin(float age,float charge,float maximumSpeed){
    float elapsed=max(0.,age-80.);
    float span=max(1.,charge*.98-80.);
    float q=min(elapsed,span);
    return .035*(q+(maximumSpeed-1.)*q*q*q/(3.*span*span)+maximumSpeed*max(0.,elapsed-span));
}
void main(){
    vec3 baseColor=texture(SceneColor,uv).rgb;
    vec3 original=baseColor;
    float depth=texture(SceneDepth,uv).r;
    float age=timing.x,charge=max(1.,timing.y),mainRadius=clamp(timing.z,5.,65.),fade=sat(timing.w);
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
    // Main singularity optical lens. The screen displacement approximates an
    // inverse-impact-parameter deflection, not the old oscillating terrain ripple.
    // Destination AND source must lie behind the lens plane (or be sky).
    // Keep the original ray and sceneDistance for opaque geometry depth testing.
    float lensReveal=0.;
    vec3 lensColor=vec3(0.);
    float lensLife=eased((p-.12)/.23)*(1.-eased((after+1.)/24.));
    float lensPower=optical.x*lensLife*(.85+.15*eased((p-.72)/.25));
    if(lensPower>.001 && mainLensProjection.z>.00001 && optical.z>.01){
        vec3 lensCenter=target+vec3(0.,optical.z*(1.-2.*preset.x),0.);
        float centerDist=length(lensCenter);
        float along=dot(ray,lensCenter);
        if(centerDist>optical.z*1.05 && along>0.){
            vec3 axis=lensCenter/centerDist;
            float miss=length(lensCenter-ray*along)/optical.z;
            // Broad, smooth optical field. Inverse radius gives a strong
            // near-rim bend without a watery, oscillating displacement.
            float inner=smoothstep(.97,1.065,miss);
            float outer=1.-smoothstep(1.+(optical.y-1.)*.55,optical.y,miss);
            float profile=inner*outer/pow(max(miss,1.),.65);
            vec2 lensDelta=(uv-mainLensProjection.xy)*aspect;
            float lensDeltaLength=length(lensDelta);
            // The destination test uses unwarped world depth, not the ripple sample.
            vec3 destination=surface?unproject(uv,depth):ray*100000.;
            bool behind=!surface||dot(destination,axis)>=centerDist;
            if(behind && profile>.00001 && lensDeltaLength>.00001){
                // Backward ray mapping samples inward; background features are
                // magnified and stretched outwards around the singularity.
                float offset=min(.32,mainLensProjection.z*1.85*lensPower*profile);
                vec2 sampleUV=uv-lensDelta/lensDeltaLength/aspect*offset;
                if(all(greaterThanEqual(sampleUV,vec2(.001)))&&all(lessThanEqual(sampleUV,vec2(.999)))){
                    float sourceDepth=texture(SceneDepth,sampleUV).r;
                    bool sourceSurface=sourceDepth>0.0000001;
                    vec3 sourceHit=sourceSurface?unproject(sampleUV,sourceDepth):ray*100000.;
                    if(!sourceSurface||dot(sourceHit,axis)>=centerDist){
                        // Keep the terrain illumination and actual occlusion on
                        // the destination geometry. Reveal the optical sample as
                        // its own layer, preventing warped terrain-normal seams.
                        vec3 warpedColor=texture(SceneColor,sampleUV).rgb;
                        float gray=dot(warpedColor,vec3(.2126,.7152,.0722));
                        // Preserve the monochrome blackout: luminance only.
                        // No RGB scene colour is restored by optical lensing.
                        lensColor=vec3(pow(clamp(gray,0.,1.),.82));
                        lensReveal=min(.98,1.30*lensPower*inner*outer);
                    }
                }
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
    // Reveal the lensed background locally in the otherwise dark cinematic.
    // Do this before any black core or secondary geometry is composited.
    scene=mix(scene,lensColor,lensReveal);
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
    // Six separate sky strikes create orbiting void fragments, never billboards.
    if(age>=72. && after<2.2){
        float nearest=min(sceneDistance,mainEntry);
        float best=nearest;
        vec3 fragmentColor=scene;
        float fragmentMix=0.;
        vec3 fragmentGlow=vec3(0.);
        float collapse=eased((p-.86)/.12);
        float vanish=1.-eased((after+.02)/.30);
        // Server-snapshotted full radius is independent of animation/collapse.
        float orbitMain=mainRadius;
        float gap=studio.z>=1.?clamp(shape.z,0.,100.):1.;
        float fullOrbit=orbitMain+preset.y+gap;
        vec3 spawnAxis=vec3(0.);
        float spawnLow=0.,spawnHigh=0.,spawnIntensity=0.;
        for(int i=0;i<6;i++){
            float arrival=orbArrival(i);
            float since=age-arrival;
            float phase=float(i)*1.04719755;
            // A stationary column grows downwards from the sky, then fades
            // at the original landing point as its newly born orb moves away.
            if(since>=-8. && since<8.){
                float landing=phase+orbSpin(arrival,charge,preset.z);
                spawnAxis=target+vec3(cos(landing)*fullOrbit,0.,sin(landing)*fullOrbit);
                float heightAbove=160.;
                spawnHigh=target.y+heightAbove;
                spawnLow=target.y+heightAbove*(1.-eased((since+8.)/8.));
                spawnIntensity=1.-eased((since-2.)/6.);
            }
            if(since<0.)continue;
            float growth=eased(since/4.);
            float theta=phase+orbSpin(age,charge,preset.z);
            float radial=mix(fullOrbit,0.,collapse);
            float r=max(.01,preset.y*growth*(1.-.25*collapse));
            float altitude=r*(1.-2.*secondaryBurial);
            vec3 center=target+vec3(cos(theta)*radial,altitude,sin(theta)*radial);
            float visibility=growth*vanish;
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
        }
        scene=mix(scene,fragmentColor,fragmentMix)+(opaqueCore?vec3(0.):fragmentGlow);
        // Render the active descending shaft in front of the nearest opaque
        // sphere or world surface only. Its core is independent of rim brightness.
        if(spawnIntensity>.001 && spawnHigh>spawnLow){
            float path=columnPath(ray,spawnAxis,1.25,spawnLow,spawnHigh,best);
            float halo=columnPath(ray,spawnAxis,2.,spawnLow,spawnHigh,best);
            float core=1.-exp(-path*2.4);
            scene=mix(scene,vec3(1.),core*spawnIntensity);
            scene+=WHITE*(1.-exp(-halo*.2))*.14*spawnIntensity*(1.-core);
        }
    }
    // A world-anchored, finite analytic cylinder: no sprites or screen-space beam.
    // The core fills the configured main orb's excavation footprint.
    if(strike>0.){
        vec3 axis=vec3(target.x,0.,target.z);
        float top=target.y+1024.;
        float path=columnPath(ray,axis,mainRadius,target.y,top,sceneDistance);
        float halo=columnPath(ray,axis,mainRadius+max(1.,mainRadius*.15),target.y,top,sceneDistance);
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
