#version 330
// EVENT_HORIZON_STUDIO_ABI=21
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D SceneColor;
uniform sampler2D SceneDepth;
layout(location=0) in vec2 uv;
layout(location=1) flat in mat4 inverseViewProjection;
layout(location=5) flat in vec4 timing;
layout(location=6) flat in vec4 shape;
layout(location=7) flat in vec3 target;
layout(location=8) flat in vec4 lensAnchor;
layout(location=9) flat in vec4 studio;
layout(location=10) flat in float secondaryBurial;
layout(location=11) flat in vec3 mainLensProjection;
layout(location=12) flat in vec4 optical;
layout(location=13) flat in vec4 projectionX;
layout(location=14) flat in vec4 projectionY;
layout(location=15) flat in vec4 projectionW;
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
// One position/size function for the optical fields and visible fragments.
vec4 fragmentSphere(int i,float age,float charge,float orbit,float convergence,float size,float speed){
    float growth=eased((age-orbArrival(i))/4.);
    float theta=float(i)*1.04719755+orbSpin(age,charge,speed);
    float radial=mix(orbit,0.,convergence);
    float r=max(.01,size*growth*(1.-.25*convergence));
    return vec4(target+vec3(cos(theta)*radial,r*(1.-2.*secondaryBurial),sin(theta)*radial),r);
}
// Scale the entire finite contour train, not just its inner phase.
// Every nominal ring radius is multiplied by the same scale.  The
// envelope and perturbations shrink with the train; none remain outside it.
float ringTrainScale(float progress,float after,float strength){
    if(strength<=.0001)return 1.;
    if(after<0.){
        float t=sat((progress-.86)/.14);
        return 1.-pow(t,mix(1.25,2.5,strength));
    }
    float t=sat(after/36.);
    return 1.-pow(1.-t,mix(1.35,3.2,strength));
}
float ringTrainPhase(float progress,float after,float strength){
    float normalPhase=progress*1.55+max(after,0.)*.007;
    if(strength<=.0001||progress<.86)return normalPhase;
    // Freeze the ring identities during convergence; rejoin the normal
    // scrolling phase smoothly by the end of the outward burst.
    return after<0.? .86*1.55 : mix(.86*1.55,normalPhase,eased(after/36.));
}
// Original procedural rigid fragments. No block edits, texture overlay,
// or entity spawning. Ray-box intersection gives real faceted 3D silhouettes.
float debrisHash(float n){return fract(sin(n*127.1+311.7)*43758.5453);}
mat3 debrisRotation(float a,float b){
    float c=cos(a),s=sin(a),d=cos(b),e=sin(b);
    return mat3(c,0.,-s, s*e,d,c*e, s*d,-e,c*d);
}
float debrisBox(vec3 ray,vec3 center,mat3 rotation,vec3 size,out vec3 normal){
    vec3 o=transpose(rotation)*(-center);
    vec3 d=transpose(rotation)*ray;
    vec3 safe=sign(d+vec3(1e-10))*max(abs(d),vec3(1e-6));
    vec3 t0=(-size-o)/safe,t1=(size-o)/safe;
    vec3 lo=min(t0,t1),hi=max(t0,t1);
    float near=max(max(lo.x,lo.y),lo.z),far=min(min(hi.x,hi.y),hi.z);
    if(far<max(near,0.))return 1e20;
    float entry=near>0.?near:far;
    vec3 q=(o+d*entry)/size;
    vec3 aq=abs(q);
    vec3 face=aq.x>=aq.y&&aq.x>=aq.z?vec3(sign(q.x),0.,0.):aq.y>=aq.z?vec3(0.,sign(q.y),0.):vec3(0.,0.,sign(q.z));
    normal=rotation*face;
    return entry;
}
vec4 debrisField(vec3 ray,float age,float p,float mainRadius,float orbit,float limit){
    if(age<55.||age>=240.)return vec4(0.);
    float convergence=pow(sat((p-.84)/.16),1.65);
    float reach=min(130.,max(mainRadius*3.4,orbit+28.));
    // Coarse bound rejects pixels outside the entire debris region.
    if(sphereEntry(ray,target+vec3(0.,20.,0.),reach+30.)>=limit)return vec4(0.);
    float nearest=limit;
    vec3 color=vec3(0.);
    float alpha=0.;
    for(int i=0;i<36;i++){
        float n=float(i),seed=debrisHash(n+2.);
        float birth=55.+mod(n*17.,100.);
        if(age<=birth)continue;
        float life=eased((age-birth)/48.);
        float size=mix(.48,1.65,debrisHash(n+21.));
        float radial=mix(mainRadius+7.,reach,seed);
        float angle=n*2.399963+(.011+.019*debrisHash(n+6.))*(age-birth)*life+3.5*convergence;
        radial*=mix(1.,.65,life)*(1.-convergence);
        float altitude=mix(0.,12.+34.*debrisHash(n+10.),life)*(1.-convergence);
        vec3 center=target+vec3(cos(angle)*radial,altitude+size*(1.-convergence),sin(angle)*radial);
        float visibility=eased((age-birth)/7.)*(1.-eased((convergence-.85)/.15));
        if(visibility<.001)continue;
        size*=1.-.72*convergence;
        float along=dot(ray,center);
        if(along<=0.||along-size*2.>nearest)continue;
        vec3 miss=center-ray*along;
        if(dot(miss,miss)>size*size*3.)continue;
        mat3 rotation=debrisRotation(age*.035+n,age*.025+n*1.7);
        vec3 normal=vec3(0.);
        float entry=debrisBox(ray,center,rotation,vec3(size,size*.77,size*.90),normal);
        if(entry<nearest){
            nearest=entry;
            float shade=.12+.42*max(0.,dot(normal,normalize(vec3(.4,.9,.3))));
            float edge=pow(1.-abs(dot(normal,ray)),2.);
            color=vec3(shade+.16*edge);
            alpha=visibility;
        }
    }
    return vec4(color,alpha);
}
// A spherical volume clipped to the upper hemisphere and actual scene
// depth. Unlike a single surface intersection, this also works from inside
// the pressure dome and when foreground geometry cuts through its thickness.
float pressureVolume(vec3 ray,vec3 center,float radius,float limit){
    if(radius<=.001)return 0.;
    float b=dot(ray,center);
    float disc=b*b-dot(center,center)+radius*radius;
    if(disc<0.)return 0.;
    float root=sqrt(max(0.,disc));
    float lo=max(0.,b-root),hi=min(limit,b+root);
    if(abs(ray.y)<1e-7){
        if(center.y>0.)return 0.;
    }else if(ray.y>0.)lo=max(lo,center.y/ray.y);
    else hi=min(hi,center.y/ray.y);
    return max(0.,hi-lo);
}
float pressureShellPath(vec3 ray,float radius,float width,float limit){
    float outer=pressureVolume(ray,target,radius+width,limit);
    if(outer<=0.)return 0.;
    return max(0.,outer-pressureVolume(ray,target,max(.001,radius-width),limit));
}
// Procedural world-space lightning: interpolate noise in time so the
// electrical channels deform instead of flashing randomly each frame.
float arcNoise(float seed,float time){
    float k=floor(time);
    return mix(debrisHash(seed+k*7.31),debrisHash(seed+(k+1.)*7.31),eased(fract(time)))*2.-1.;
}
vec3 arcPoint(vec3 a,vec3 b,vec3 side,float u,float seed,float age,float unstable){
    float span=length(b-a);
    float envelope=sin(3.14159265*u);
    float clock=age*(.22+.42*unstable);
    float key=seed+u*67.;
    float jag=arcNoise(key,clock);
    float lift=span*(.17+.06*unstable);
    return mix(a,b,u)+envelope*(side*jag*span*(.065+.065*unstable)
           +vec3(0.,lift+arcNoise(key+19.,clock)*span*.055,0.));
}
// Closest ray/segment approach after clipping to the original scene and
// sphere depth and the exposed ground plane. Handles parallel rays safely.
float arcDistance(vec3 ray,vec3 a,vec3 b,float limit){
    float lo=0.,hi=1.;
    vec3 v=b-a;
    float ta=dot(ray,a),tv=dot(ray,v);
    if(abs(tv)<1e-7){
        if(ta<0.||ta>=limit)return 1e20;
    }else{
        float x=-ta/tv,y=(limit-ta)/tv;
        lo=max(lo,min(x,y));hi=min(hi,max(x,y));
    }
    if(abs(v.y)<1e-7){
        if(a.y<target.y)return 1e20;
    }else{
        float k=(target.y-a.y)/v.y;
        if(v.y>0.)lo=max(lo,k);else hi=min(hi,k);
    }
    if(hi<lo)return 1e20;
    vec3 ap=a-ray*ta;
    vec3 vp=v-ray*tv;
    float u=clamp(-dot(ap,vp)/max(1e-7,dot(vp,vp)),lo,hi);
    return length(ap+vp*u);
}
float arcLight(vec3 ray,vec3 a,vec3 b,float limit,float thickness){
    float distanceToArc=arcDistance(ray,a,b,limit);
    float viewDistance=max(1.,length((a+b)*.5));
    // A bounded screen-pixel width keeps thin channels readable at distance.
    float pixelWorld=viewDistance*2./(max(1e-4,length(projectionY.xyz))*float(textureSize(SceneDepth,0).y));
    float width=max(thickness,min(.85,pixelWorld*.65));
    return .90*bump(distanceToArc,width)+.18*bump(distanceToArc,width*3.2);
}
float singularityArcs(vec3 ray,float age,float charge,float p,float radius,
                     vec3 mainCenter,float orbit,float convergence,vec4 preset,float limit){
    if(age<84.||age>=charge)return 0.;
    float unstable=eased((p-.55)/.40);
    float life=1.-eased((p-.955)/.045);
    if(life<.001)return 0.;
    float total=0.;
    for(int i=0;i<6;i++){
        float since=age-orbArrival(i);
        if(since<4.)continue;
        vec4 orb=fragmentSphere(i,age,charge,orbit,convergence,preset.y,preset.z);
        vec2 delta=orb.xz-mainCenter.xz;
        float separation=length(delta);
        if(separation<radius+orb.w+1.)continue;
        vec2 dir=delta/separation;
        vec3 horizontal=vec3(dir.x,0.,dir.y),side=vec3(-dir.y,0.,dir.x);
        // Connect exposed upper flanks, not the black interiors.
        vec3 a=mainCenter+radius*(horizontal*.8+vec3(0.,.6,0.));
        vec3 b=orb.xyz+orb.w*(-horizontal*.8+vec3(0.,.6,0.));
        a.y=max(a.y,target.y+.2);b.y=max(b.y,target.y+.2);
        float span=length(b-a);
        // Broad-phase ray bound before evaluating the jagged polyline.
        vec3 mid=(a+b)*.5+vec3(0.,span*.12,0.);
        float bound=span*.78+3.;
        float along=max(0.,dot(ray,mid));
        if(length(mid-ray*along)>bound||along-bound>limit)continue;
        float seed=float(i)*117.7+9.;
        float intensity=eased((since-4.)/12.)*life*(.48+.52*unstable)
                      *(.78+.22*arcNoise(seed+22.,age*.40));
        float thickness=.16+.13*unstable;
        vec3 prev=a;
        float light=0.;
        for(int j=1;j<=8;j++){
            float u=float(j)/8.;
            vec3 next=arcPoint(a,b,side,u,seed,age,unstable);
            light=max(light,arcLight(ray,prev,next,limit,thickness));
            prev=next;
        }
        // A short two-segment fork sprouts from the central channel as
        // the charge becomes unstable; its root follows the same noise.
        if(unstable>.15){
            vec3 root=arcPoint(a,b,side,.5,seed,age,unstable);
            float signSide=i%2==0?1.:-1.;
            vec3 elbow=root+side*span*.11*signSide+vec3(0.,span*.10,0.);
            vec3 tip=elbow+side*span*.09*signSide+horizontal*span*.11
                     +vec3(0.,span*(.10+.045*arcNoise(seed+36.,age*.45)),0.);
            float branch=max(arcLight(ray,root,elbow,limit,thickness*.65),
                             arcLight(ray,elbow,tip,limit,thickness*.5));
            light=max(light,branch*.65*unstable);
        }
        total+=light*intensity;
    }
    return min(1.3,total);
}
// Finite annular slab, not a screen billboard or a painted ground ring.
// Return the horizontal-cylinder intersection; then clip the slab to Y,
// the camera, and the original nearest opaque geometry.
vec2 diskCylinder(vec3 ray,vec3 center,float radius){
    vec2 d=ray.xz,o=-center.xz;
    float a=dot(d,d),b=dot(o,d),c=dot(o,o)-radius*radius;
    if(a<1e-8)return c<=0.?vec2(-1e20,1e20):vec2(1.,-1.);
    float disc=b*b-a*c;
    if(disc<0.)return vec2(1.,-1.);
    float root=sqrt(max(0.,disc));
    return vec2((-b-root)/a,(-b+root)/a);
}
float diskDensity(vec3 q,float inner,float outer,float age,float unstable){
    float radius=length(q.xz);
    float u=sat((radius-inner)/max(.001,outer-inner));
    float edge=smoothstep(inner,inner+(outer-inner)*.045,radius)
              *(1.-smoothstep(outer-(outer-inner)*.18,outer,radius));
    float theta=atan(q.z,q.x+.00001);
    // Differential rotation, with inner channels moving fastest.
    float spin=age*.10*pow(max(radius/inner,1.),-1.5)*(1.+.85*unstable);
    float angle=theta-spin;
    float spiral=angle*5.+u*18.+2.*sin(angle*2.-u*9.);
    float filament=pow(.5+.5*sin(spiral),7.);
    float fine=pow(.5+.5*sin(angle*13.+u*51.+sin(angle*4.)*2.),10.);
    float streak=.32+.68*pow(.5+.5*sin(angle*3.+u*14.),3.);
    float hot=exp(-u*6.);
    // White inner rim and sheared, inward-wound streams; no source RGB.
    return edge*(.045+.42*hot+.56*filament*streak+.24*fine)*(.95+.25*unstable);
}
float diskIntegrate(vec3 ray,vec3 center,vec2 span,float inner,float outer,float thickness,float age,float unstable){
    float distance=span.y-span.x;
    if(distance<=.0001)return 0.;
    float density=0.;
    for(int i=0;i<4;i++){
        float t=mix(span.x,span.y,(float(i)+.5)/4.);
        vec3 q=ray*t-center;
        density+=diskDensity(q,inner,outer,age,unstable);
    }
    return density*.25*min(2.2,distance/max(thickness*2.,.01));
}
float accretionDisk(vec3 ray,vec3 orb,float radius,float age,float p,float limit,float opening){
    float birth=eased((p-.24)/.19)*opening;
    float unstable=eased((p-.60)/.34);
    float collapse=eased((p-.86)/.125);
    float life=birth*(1.-eased((p-.935)/.06));
    if(life<.001||radius<.1)return 0.;
    float inner=radius*1.035;
    float outer=mix(radius*2.45,inner+radius*.10,collapse);
    float halfHeight=radius*mix(.075,.025,collapse);
    // The main orb is half-buried in the fixed preset. Lift the disk just
    // above the ground instead of drawing an invisible equatorial plane.
    vec3 center=orb;
    center.y=max(target.y+halfHeight+.12,orb.y+radius*.22);
    vec2 span=diskCylinder(ray,center,outer);
    span=vec2(max(0.,span.x),min(limit,span.y));
    if(abs(ray.y)<1e-7){
        if(abs(center.y)>halfHeight)span=vec2(1.,-1.);
    }else{
        float t0=(center.y-halfHeight)/ray.y,t1=(center.y+halfHeight)/ray.y;
        span=vec2(max(span.x,min(t0,t1)),min(span.y,max(t0,t1)));
    }
    float direct=0.;
    if(span.y>span.x){
        vec2 hole=diskCylinder(ray,center,inner);
        if(hole.y>hole.x && hole.y>span.x && hole.x<span.y){
            direct+=diskIntegrate(ray,center,vec2(span.x,min(span.y,hole.x)),inner,outer,halfHeight,age,unstable);
            direct+=diskIntegrate(ray,center,vec2(max(span.x,hole.y),span.y),inner,outer,halfHeight,age,unstable);
        }else direct=diskIntegrate(ray,center,span,inner,outer,halfHeight,age,unstable);
    }
    // Approximate a secondary image of the far-side disk by bending a ray
    // near the silhouette toward the mass. Never draw inside the opaque core
    // or sample the actual scene texture. Both path lengths respect depth.
    float lensed=0.;
    float along=dot(ray,orb);
    vec3 offset=orb-ray*along;
    float miss=length(offset)/radius;
    if(along>0. && along<limit && miss>1.025 && miss<1.65 && length(orb)>radius*1.1){
        float profile=smoothstep(1.025,1.12,miss)*(1.-smoothstep(1.28,1.65,miss));
        vec3 bent=normalize(ray+normalize(offset)*(.22*profile));
        vec3 origin=ray*along;
        if(abs(bent.y)>1e-6){
            float t=(center.y-origin.y)/bent.y;
            if(t>0. && along+t<limit){
                vec3 q=origin+bent*t-center;
                if(length(q.xz)>inner && length(q.xz)<outer)
                    lensed=diskDensity(q,inner,outer,age,unstable)*profile*.85;
            }
        }
    }
    return life*min(1.35,direct+lensed);
}
// Each polar jet is an analytic, finite column containing a narrow core,
// diffuse sheath and three twisting filaments. A broad cylinder bound
// avoids integration for rays that cannot intersect the jet.
float polarJet(vec3 ray,vec3 orb,float radius,float age,float p,float limit,float polarity){
    float growth=eased((p-.40)/.25);
    float unstable=eased((p-.65)/.29);
    float collapse=eased((p-.86)/.12);
    float life=growth*(1.-eased((p-.935)/.055));
    if(life<.001||radius<.1)return 0.;
    float extent=radius*mix(2.,8.,growth)*(1.-.84*collapse);
    if(polarity<0.)extent*=.70;
    float base=orb.y+polarity*radius*.995;
    float end=base+polarity*extent;
    float low=min(base,end),high=max(base,end);
    float maxWidth=radius*.34;
    vec2 span=diskCylinder(ray,orb,maxWidth);
    span=vec2(max(0.,span.x),min(limit,span.y));
    if(abs(ray.y)<1e-7){
        if(low>0.||high<0.)return 0.;
    }else{
        float t0=low/ray.y,t1=high/ray.y;
        span=vec2(max(span.x,min(t0,t1)),min(span.y,max(t0,t1)));
    }
    if(span.y<=span.x)return 0.;
    float lengthAlong=span.y-span.x;
    float optical=0.;
    // Fixed eight samples in a bounded interval, independent of world size.
    for(int i=0;i<8;i++){
        float t=mix(span.x,span.y,(float(i)+.5)/8.);
        vec3 q=ray*t-orb;
        float h=clamp((q.y*polarity-radius*.995)/extent,0.,1.);
        float phase=h*13.-age*(.24+.25*unstable)*polarity;
        float width=radius*(.12+.13*h)*(1.-.38*collapse);
        vec2 bend=vec2(sin(phase*.41),cos(phase*.38))*radius*.065*h*unstable;
        vec2 local=q.xz-bend;
        float r=length(local);
        float theta=atan(local.y,local.x+.00001);
        float pulse=.72+.28*sin(h*32.-age*.42);
        float core=exp(-pow(r/max(.04,width*.23),2.));
        float sheath=exp(-pow(r/max(.04,width*.88),2.));
        float helix=pow(.5+.5*cos(theta*3.+phase*3.),10.);
        float filament=bump(r-width*.63,max(.05,width*.13))*helix;
        float axial=(1.-eased((h-.72)/.28))*(.8+.2*eased(h/.08));
        optical+=(core*.92+sheath*.14+filament*(.62+.35*unstable))*pulse*axial;
    }
    optical*=lengthAlong/(8.*max(.05,radius*.10));
    return life*(1.-exp(-optical*1.7));
}
void main(){
    vec3 baseColor=texture(SceneColor,uv).rgb;
    vec3 original=baseColor;
    float depth=texture(SceneDepth,uv).r;
    float age=timing.x,charge=max(1.,timing.y),mainRadius=clamp(timing.z,5.,65.),fade=sat(timing.w);
    // Preserve formation timing and insert four seconds of absolute black.
    float suspenseVisibility=1.;
    if(charge==320.){
        if(age>=240. && age<320.){
            fragColor=vec4(0.,0.,0.,1.);
            return;
        }
        if(age<240.)suspenseVisibility=eased((240.-age)/8.);
        else age-=80.;
        charge=240.;
    }
    float p=sat(age/charge),after=age-charge;
    float strike=discharge(after);
    // Old test harnesses / zero-filled metadata use the established V2.5.6 defaults.
    vec4 preset=studio.z>=1.?studio:vec4(.5,5.,9.,1.);
    // Minecraft 26.3 uses reverse depth: clear value 0, near 1.
    vec3 ray=normalize(unproject(uv,1.));
    bool surface=depth>0.0000001;
    vec3 hit=surface?unproject(uv,depth):ray*100000.;
    float sceneDistance=surface?max(0.,dot(hit,ray)):1e20;
    bool destinationSurface=surface;
    vec3 destinationHit=hit;
    vec2 opticalUV=uv;
    // The same expanding 3D front drives both the optical distortion and glow.
    float pressureT=sat(after/48.);
    float pressureRadius=mix(mainRadius*.65,260.,1.-pow(1.-pressureT,1.7));
    float pressureWidth=mix(2.2,6.5,pressureT);
    float pressureLife=(lensAnchor.w>=.49 && after>=0. && after<48.)?eased(after/1.5)*(1.-eased((pressureT-.62)/.38)):0.;
    float pressurePath=pressureLife>.0001?pressureShellPath(ray,pressureRadius,pressureWidth,sceneDistance):0.;
    float pressureDisplacement=0.;
    vec3 mainPlaneAxis=vec3(0.);
    float mainPlaneDistance=0.;
    // Bounded, target-relative refraction. Warp colour AND depth together, only on
    // nearby world surfaces. Foreground objects outside the field remain undistorted.
    vec3 initialLocal=hit-target;
    float initialDist=length(initialLocal);
    float collapse=bump(after-5.,22.);
    float field=eased((p-.15)/.35)*(1.-eased((after-32.)/82.));
    vec2 aspect=vec2(float(textureSize(SceneColor,0).x)/float(textureSize(SceneColor,0).y),1.);
    vec2 delta=(uv-lensAnchor.xy)*aspect;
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
    // Refract only illuminated terrain near the advancing pressure front.
    // Keep the original world depth for geometry; never sample sky or reveal
    // ordinary world imagery through the blackout. Reject depth discontinuities.
    if(destinationSurface && pressurePath>.001){
        float q=(length(destinationHit-target)-pressureRadius)/max(pressureWidth*2.5,.01);
        float localFront=exp(-q*q*.72);
        pressureDisplacement=-pressureWidth*1.65*q*localFront*pressureLife;
        float len=length(delta);
        if(len>.0001 && localFront>.015 && lensAnchor.x>-1.){
            float magnitude=min(.035,.022*pressureLife*localFront*(1.+.35*q));
            vec2 sourceUV=uv+delta/len/aspect*magnitude;
            if(all(greaterThanEqual(sourceUV,vec2(.001)))&&all(lessThanEqual(sourceUV,vec2(.999)))){
                float sourceDepth=texture(SceneDepth,sourceUV).r;
                if(sourceDepth>0.0000001){
                    vec3 sourceHit=unproject(sourceUV,sourceDepth);
                    if(abs(length(sourceHit)-length(destinationHit))<max(3.,sceneDistance*.065)){
                        hit=sourceHit;
                        original=vec3(dot(texture(SceneColor,sourceUV).rgb,vec3(.2126,.7152,.0722)));
                        opticalUV=sourceUV;
                    }
                }
            }
        }
    }
    // Main singularity optical lens. The screen displacement approximates an
    // inverse-impact-parameter deflection, not the old oscillating terrain ripple.
    // Destination AND source must lie behind the lens plane (or be sky).
    // Keep the original ray and sceneDistance for opaque geometry depth testing.
    // Warp only the inputs to the cinematic terrain shader, not raw world RGB.
    float fragmentConvergence=eased((p-.86)/.12);
    float fragmentVanish=1.-eased((after+.02)/.30);
    float fragmentOrbit=mainRadius+preset.y+(studio.z>=1.?clamp(shape.z,0.,100.):1.);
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
                        // Evaluate the existing blackout and contour lighting at
                        // the displaced world position. Do not reveal or blend
                        // ordinary world imagery, even as grayscale. Sky stays
                        // unlit and only illuminated surfaces carry the bend.
                        vec3 warpedColor=texture(SceneColor,sampleUV).rgb;
                        float gray=dot(warpedColor,vec3(.2126,.7152,.0722));
                        hit=sourceHit;
                        surface=sourceSurface;
                        original=vec3(gray);
                        opticalUV=sampleUV;
                        mainPlaneAxis=axis;
                        mainPlaneDistance=centerDist;
                    }
                }
            }
        }
    }
    // Secondary lenses use exactly the same animated spheres as their cores.
    // Choose the strongest local secondary field rather than stacking six
    // unbounded displacements when the fragments converge.
    if(optical.w>.001 && age>=80. && after<0.){
        float bestOffset=0.;
        vec2 bestShift=vec2(0.);
        vec3 bestAxis=vec3(0.);
        float bestPlane=0.;
        float speedBoost=.78+.22*eased((p-.55)/.40);
        for(int i=0;i<6;i++){
            float since=age-orbArrival(i);
            if(since<0.)continue;
            float growth=eased(since/4.);
            float visibility=growth*fragmentVanish;
            if(visibility<.002)continue;
            vec4 orb=fragmentSphere(i,age,charge,fragmentOrbit,fragmentConvergence,preset.y,preset.z);
            float distanceToOrb=length(orb.xyz);
            float along=dot(ray,orb.xyz);
            if(distanceToOrb<=orb.w*1.05 || along<=0.)continue;
            float miss=length(orb.xyz-ray*along)/orb.w;
            if(miss<=.97 || miss>=optical.y)continue;
            vec3 axis=orb.xyz/distanceToOrb;
            if(destinationSurface && dot(destinationHit,axis)<distanceToOrb)continue;
            vec4 point=vec4(orb.xyz,1.);
            float w=dot(projectionW,point);
            if(w<=.01)continue;
            vec2 centerUV=vec2(dot(projectionX,point),dot(projectionY,point))/w*.5+.5;
            vec2 offsetDir=(uv-centerUV)*aspect;
            float len=length(offsetDir);
            if(len<.00001)continue;
            float inner=smoothstep(.97,1.065,miss);
            float outer=1.-smoothstep(1.+(optical.y-1.)*.55,optical.y,miss);
            float profile=inner*outer/pow(max(miss,1.),.65);
            float projectedRadius=length(projectionY.xyz)*orb.w/(2.*w);
            float amount=min(.12,projectedRadius*2.3*optical.w*visibility*speedBoost*profile);
            if(amount>bestOffset){
                bestOffset=amount;
                bestShift=offsetDir/len/aspect*amount;
                bestAxis=axis;
                bestPlane=distanceToOrb;
            }
        }
        // At most one additional depth/colour sample. Maintain main-lens
        // occlusion if both fields influence this pixel.
        if(bestOffset>.00001){
            vec2 sampleUV=opticalUV-bestShift;
            if(all(greaterThanEqual(sampleUV,vec2(.001)))&&all(lessThanEqual(sampleUV,vec2(.999)))){
                float sourceDepth=texture(SceneDepth,sampleUV).r;
                bool sourceSurface=sourceDepth>0.0000001;
                vec3 sourceHit=sourceSurface?unproject(sampleUV,sourceDepth):ray*100000.;
                bool secondaryBehind=!sourceSurface||dot(sourceHit,bestAxis)>=bestPlane;
                bool mainBehind=!sourceSurface||mainPlaneDistance<=0.||dot(sourceHit,mainPlaneAxis)>=mainPlaneDistance;
                if(secondaryBehind && mainBehind){
                    hit=sourceHit;
                    surface=sourceSurface;
                    original=vec3(dot(texture(SceneColor,sampleUV).rgb,vec3(.2126,.7152,.0722)));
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
        float spacing=14.5;
        float strength=lensAnchor.z;
        float ringScale=ringTrainScale(p,after,strength);
        float safeScale=max(ringScale,.012);
        // Map destination radius to a fixed ring train. Multiplying its
        // outer envelope by the same scale prevents new rings wrapping in.
        float sourceRadius=dist/safeScale;
        float contourDistance=max(0.,sourceRadius+warp+pressureDisplacement/safeScale);
        float coordinate=contourDistance/spacing-ringTrainPhase(p,after,strength);
        float ringDistance=abs(fract(coordinate+.5)-.5)*spacing;
        float aa=clamp(fwidth(dist),.06,1.6);
        if(strength>.0001 && p>=.86 && after<36.)aa=clamp(fwidth(contourDistance),.06,1.6);
        float ringZone=(1.-smoothstep(reach*.64,reach,sourceRadius))*smoothstep(.008,.045,ringScale);
        float textureMod=.74+.16*sin(phase*5.+dist*.075)+.10*cos(local.x*.17-local.z*.12);
        float bands=bump(ringDistance,.64+aa*.52)*ringZone*textureMod;
        float broad=bump(ringDistance,2.0+aa*.7)*ringZone;
        // One immediate outward train, with no delayed independent rings.
        // Boost the same lines during the first part of the release.
        float release=after>=0. && after<36.?strength*eased(after/1.5)*(1.-eased(after/36.)):0.;
        float burst=1.+.65*release;
        float center=exp(-dist/38.)*envelope;
        float light=envelope*(burst*(.92*bands+.16*broad)+.023*zone);
        vec3 material=mix(vec3(luma),original,.24);
        scene=COLD*(.10+1.10*material)*light*relief;
        scene+=WHITE*bands*.39*envelope*burst + COLD*(broad*.022*envelope*burst + center*.012);
        // A small residual glow holds the crater in view throughout the extended blackout.
        scene+=COLD*(.009+.035*luma)*zone*rise*(1.-eased((after-150.)/410.));
        // A single local impact flare and a softer sustained wash, not repeated screen flashes.
        float flash=eased((after+1.)/3.)*(1.-eased((after-3.)/17.));
        float groundReach=exp(-dist*dist/4200.);
        scene+=WHITE*groundReach*(.88*flash+.30*strike)*(.55+.45*luma);
    }
    // The optical warp is already included in the cinematic contour shading.
    // Ground-level centre: only the exposed hemisphere may be drawn.
    // Test the actual ray intersection, not the front of a bounding box.
    float opening=shape.x*(1.-eased((after+2.)/4.)),radius=max(.01,shape.y);
    vec3 mainCenter=target+vec3(0.,radius*(1.-2.*preset.x),0.);
    float mainEntry=1e20;
    float foregroundLimit=sceneDistance;
    bool opaqueCore=false;
    if(opening>.002){
        float along=dot(ray,mainCenter);
        if(along>0.){
            float miss=length(mainCenter-ray*along)/radius;
            float entry=sphereEntry(ray,mainCenter,radius);
            float a=max(.003,min(.035,fwidth(miss)));
            if(entry<sceneDistance && entry<1e19 && ray.y*entry>=target.y){
                mainEntry=entry;
                foregroundLimit=min(foregroundLimit,entry);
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
        float collapse=fragmentConvergence;
        float vanish=fragmentVanish;
        float fullOrbit=fragmentOrbit;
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
            vec4 orb=fragmentSphere(i,age,charge,fullOrbit,collapse,preset.y,preset.z);
            float r=orb.w;
            vec3 center=orb.xyz;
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
        foregroundLimit=min(foregroundLimit,best);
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
    // The bipolar jets follow the main singularity's poles. Lower energy
    // is naturally hidden by solid terrain via the original scene depth.
    if(mod(floor(lensAnchor.w*32.+.01),2.)>.5 && after<0. && opening>.002){
        float jets=polarJet(ray,mainCenter,radius,age,p,foregroundLimit,1.)
                  +polarJet(ray,mainCenter,radius,age,p,foregroundLimit,-1.);
        scene+=WHITE*min(1.25,jets)*opening;
    }
    // Disk is layered in front of visible opaque geometry only. The back
    // half is hidden by the main orb and foreground terrain. The bent far
    // image is restricted to rays outside the core silhouette.
    if(mod(floor(lensAnchor.w*16.+.01),2.)>.5 && after<0. && opening>.002){
        float disk=accretionDisk(ray,mainCenter,radius,age,p,foregroundLimit,opening);
        scene+=WHITE*disk;
    }
    // Electrical energy is occluded by the closest opaque sphere or terrain.
    // Draw before debris so foreground fragments retain their silhouettes.
    if(mod(floor(lensAnchor.w*8.+.01),2.)>.5 && after<0. && opening>.002){
        float arcs=singularityArcs(ray,age,charge,p,radius,mainCenter,
                                   fragmentOrbit,fragmentConvergence,preset,foregroundLimit);
        scene+=WHITE*arcs;
    }
    // Debris is visible only in front of the original scene depth and orb cores.
    // It vanishes before the complete silent-horizon blackout.
    if(mod(floor(lensAnchor.w*4.+.01),2.)>.5 && after<0.){
        vec4 debris=debrisField(ray,age,p,mainRadius,fragmentOrbit,foregroundLimit);
        scene=mix(scene,debris.rgb,debris.a);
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
    // Thin luminous pressure front, with a restrained translucent body.
    // Integrate shell thickness only in front of actual terrain; the
    // tangent path is longer and therefore naturally produces a white rim.
    // The shell can pass the camera without reversing or disappearing.
    if(pressurePath>.0001){
        float opticalDepth=pressurePath/max(pressureWidth*2.,.01);
        float body=1.-exp(-opticalDepth*.8);
        float leading=smoothstep(1.15,4.2,opticalDepth);
        float hot=1.-eased((pressureT-.12)/.88);
        scene+=WHITE*pressureLife*(body*.055+leading*(.52+.28*hot));
    }
    // During the final sliver of recovery, alpha blend with the actual late frame
    // so the normal HUD/hand returns smoothly without modifying user settings.
    float coverage=eased(fade/.075);
    fragColor=vec4(mix(baseColor,clamp(scene*suspenseVisibility,0.,1.),opaqueCore?1.:fade),opaqueCore?1.:coverage);
}
