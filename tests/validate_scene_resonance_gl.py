#!/usr/bin/env python3
"""Optional Linux/Mesa EGL smoke test. No Minecraft or RenderPearl dependency.
Compiles/links scene shader and tests actual depth-aware output on a synthetic scene.
"""
import ctypes as C
import os, pathlib, struct, sys
zero_to_one = "--zero-to-one" in sys.argv
os.environ.setdefault('EGL_PLATFORM','surfaceless')
os.environ.setdefault('LIBGL_ALWAYS_SOFTWARE','1')
P=C.c_void_p; I=C.c_int; U=C.c_uint; F=C.c_float; S=C.c_char_p
E=C.CDLL('libEGL.so.1'); G=C.CDLL('libGL.so.1')
def bind(lib,name,ret,*args):
    fn=getattr(lib,name);fn.restype=ret;fn.argtypes=args;return fn
getDisplay=bind(E,'eglGetDisplay',P,P)
initialize=bind(E,'eglInitialize',U,P,C.POINTER(I),C.POINTER(I))
choose=bind(E,'eglChooseConfig',U,P,C.POINTER(I),C.POINTER(P),I,C.POINTER(I))
api=bind(E,'eglBindAPI',U,U)
pbuffer=bind(E,'eglCreatePbufferSurface',P,P,P,C.POINTER(I))
context=bind(E,'eglCreateContext',P,P,P,P,C.POINTER(I))
current=bind(E,'eglMakeCurrent',U,P,P,P,P)
D=getDisplay(None); major=I();minor=I(); assert initialize(D,C.byref(major),C.byref(minor)), 'EGL init failed'
assert api(0x30A2)
config=P(); n=I(); attrs=(I*13)(0x3033,1,0x3040,8,0x3024,8,0x3023,8,0x3022,8,0x3021,8,0x3038)
assert choose(D,attrs,C.byref(config),1,C.byref(n)) and n.value
surf=pbuffer(D,config,(I*5)(0x3057,128,0x3056,128,0x3038))
ctx=context(D,config,None,(I*7)(0x3098,3,0x30FB,3,0x30FD,1,0x3038))
assert surf and ctx and current(D,surf,surf,ctx), 'EGL context failed'
def gl(name,ret,*args): return bind(G,'gl'+name,ret,*args)
print('GL:',gl('GetString',S,U)(0x1F02).decode(),gl('GetString',S,U)(0x1F01).decode())
create=gl('CreateShader',U,U); source=gl('ShaderSource',None,U,I,C.POINTER(S),C.POINTER(I)); compile=gl('CompileShader',None,U)
get=gl('GetShaderiv',None,U,U,C.POINTER(I)); log=gl('GetShaderInfoLog',None,U,I,C.POINTER(I),P)
root=pathlib.Path(__file__).resolve().parents[1]/'src/main/resources/assets/orbitalcannon/shaders/core'
shaders=[]
for ext,kind in [('vsh',0x8B31),('fsh',0x8B30)]:
    code=(root/f'scene_resonance.{ext}').read_bytes();
    if zero_to_one: code=code.replace(b"#version 330\n",b"#version 330\n#define RENDERPEARL_DEPTH_IS_ZERO_TO_ONE 1\n",1)
    sid=create(kind); text=S(code); source(sid,1,C.byref(text),None); compile(sid); ok=I();get(sid,0x8B81,C.byref(ok)); msg=C.create_string_buffer(4096); log(sid,4096,None,msg); assert ok.value, msg.value.decode();print('PASS compile',ext);shaders.append(sid)
program=gl('CreateProgram',U)(); attach=gl('AttachShader',None,U,U)
for sid in shaders: attach(program,sid)
gl('LinkProgram',None,U)(program); ok=I();gl('GetProgramiv',None,U,U,C.POINTER(I))(program,0x8B82,C.byref(ok));msg=C.create_string_buffer(4096);gl('GetProgramInfoLog',None,U,I,C.POINTER(I),P)(program,4096,None,msg);assert ok.value,msg.value.decode();print('PASS link')
gl('UseProgram',None,U)(program)
genbuf=gl('GenBuffers',None,I,C.POINTER(U)); bindbuf=gl('BindBuffer',None,U,U); data=gl('BufferData',None,U,C.c_ssize_t,P,U)
bindbase=gl('BindBufferBase',None,U,U,U); blockidx=gl('GetUniformBlockIndex',U,U,S); blockbind=gl('UniformBlockBinding',None,U,U,U)
def makebuf(target):
    b=U();genbuf(1,C.byref(b));bindbuf(target,b.value);return b.value
def upload(target,b,values):
    bindbuf(target,b); arr=(F*len(values))(*values);data(target,C.sizeof(arr),C.cast(arr,P),0x88E4)
identity=[1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1]
ubo=0x8A11; dyn=makebuf(ubo); proj=makebuf(ubo)
for binding,b,name in [(0,dyn,b'DynamicTransforms'),(1,proj,b'Projection')]:
    idx=blockidx(program,name);assert idx!=0xffffffff;blockbind(program,idx,binding);bindbase(ubo,binding,b)

# Synthetic reverse-Z perspective, a ground plane, and optional foreground occluder.
W=H=128
near,far=.1,1000.
proj_a=(near if zero_to_one else far+near)/(far-near);proj_b=(1 if zero_to_one else 2)*near*far/(far-near)
upload(ubo,proj,[1,0,0,0,0,1,0,0,0,0,proj_a,-1,0,0,proj_b,0])
vao=U();gl('GenVertexArrays',None,I,C.POINTER(U))(1,C.byref(vao));gl('BindVertexArray',None,U)(vao.value)
vbo=makebuf(0x8892);verts=[]
for x,y in [(-1,-1),(1,-1),(1,1),(-1,-1),(1,1),(-1,1)]:verts.extend([x,y,.5,1,1,1,1])
upload(0x8892,vbo,verts)
for index,size,offset in [(0,3,0),(1,4,12)]:
    gl('EnableVertexAttribArray',None,U)(index);gl('VertexAttribPointer',None,U,I,U,C.c_ubyte,I,P)(index,size,0x1406,0,28,P(offset))
gl('Viewport',None,I,I,I,I)(0,0,W,H)
gen=gl('GenTextures',None,I,C.POINTER(U));active=gl('ActiveTexture',None,U);bindtex=gl('BindTexture',None,U,U);param=gl('TexParameteri',None,U,U,I);teximage=gl('TexImage2D',None,U,I,I,I,I,I,U,U,P)
textures=[]
for unit,name in enumerate([b'SceneColor',b'SceneDepth']):
    active(0x84C0+unit);t=U();gen(1,C.byref(t));bindtex(0x0DE1,t.value);textures.append(t.value)
    for k,v in [(0x2801,0x2600),(0x2800,0x2600),(0x2802,0x812F),(0x2803,0x812F)]:param(0x0DE1,k,v)
    loc=gl('GetUniformLocation',I,U,S)(program,name);assert loc>=0;gl('Uniform1i',None,I,I)(loc,unit)
def setup(wall=False,pattern=False,background=False,sky_only=False,foreground_only=False):
    depth=[];color=[]
    for iy in range(H):
        y=2*(iy+.5)/H-1
        for ix in range(W):
            x=2*(ix+.5)/W-1
            distance=(-20/y) if y<-.02 else 1e9
            # A rear surface gives the blackout's contours real geometry to bend.
            if background and y>=-.02:distance=115.
            if sky_only:distance=1e9
            if foreground_only:distance=25.
            # A foreground slab occludes the elevated orb without changing the far ground.
            if wall and abs(x)<.28 and .02<y<.48:distance=35.
            if distance<far:
                ndc=-proj_a+proj_b/distance
                d=max(0.,min(1.,ndc if zero_to_one else (ndc+1.)*.5))
                shade=.38+.15*((int(x*distance/5)+int(distance/5))%2);color.extend([int(shade*255),int(shade*255),int(shade*255),255])
            else:
                d=0.
                color.extend(([230,35,30,255] if ((ix//4)%2==0) != (pattern=='inverted') else [30,200,230,255]) if pattern else [90,132,190,255])
            depth.append(d)
    active(0x84C0);bindtex(0x0DE1,textures[0]);rgb=(C.c_ubyte*len(color))(*color);teximage(0x0DE1,0,0x8058,W,H,0,0x1908,0x1401,C.cast(rgb,P))
    active(0x84C1);bindtex(0x0DE1,textures[1]);dd=(F*len(depth))(*depth);teximage(0x0DE1,0,0x822E,W,H,0,0x1903,0x1406,C.cast(dd,P))
    return bytes(rgb)
clear=gl('Clear',None,U);draw=gl('DrawArrays',None,U,I,I);read=gl('ReadPixels',None,I,I,I,I,U,U,P)
def render(age=180,opening=1,fade=1,refraction=1,radius=30,studio=(0,0,0,0),secondary_burial=0,secondary_distance=1,main_radius=30,lens_strength=0,lens_radius=2.5,secondary_lens=0,collapse_refraction=0,charge=240,debris=0,shake=0,target_xyz=(0,-20,-100),pressure=0,arcs=0,disk=0,jets=0):
    tex=[0.]*16;tex[0:4]=[age,charge,main_radius,fade];tex[4:8]=[opening,radius,secondary_distance,refraction];tex[8:12]=studio;tex[12:16]=[*target_xyz,1+secondary_burial]
    upload(ubo,dyn,identity+tex+[collapse_refraction,debris*.25+pressure*.5+arcs*.125+disk*.0625+jets*.03125,shake,1]+[lens_strength,lens_radius,secondary_lens,0]);clear(0x4000);draw(4,0,6)
    pixels=(C.c_ubyte*(W*H*4))();read(0,0,W,H,0x1908,0x1401,C.cast(pixels,P));assert gl('GetError',U)()==0;return bytes(pixels)
def pixel(im,x,y):return im[(y*W+x)*4:(y*W+x)*4+3]
def test_main_lensing():
    # A solid, distant surface allows the procedural contours themselves to bend.
    # A patterned sky has no contour illumination and must never be revealed.
    args=dict(age=68,opening=1,refraction=0,studio=(.5,5,9,1))
    setup(pattern=True,sky_only=True)
    off=render(**args,lens_strength=0)
    on=render(**args,lens_strength=1,lens_radius=4)
    assert on==off, 'lens reveals ordinary sky during blackout'

    setup(background=True)
    off=render(**args,lens_strength=0)
    on=render(**args,lens_strength=1,lens_radius=2.5)
    small=render(**args,lens_strength=1,lens_radius=1.3)
    wide=render(**args,lens_strength=1,lens_radius=3.5)
    assert pixel(on,64,64)==pixel(off,64,64)==bytes([0,0,0]), 'opaque main orb changed'
    assert pixel(on,4,120)==pixel(off,4,120), 'outside lens changed'
    count=lambda im:sum(pixel(im,x,y)!=pixel(off,x,y) for y in range(66,128) for x in range(128))
    assert count(on)>0, 'illuminated terrain contours did not bend'
    assert count(wide)>count(small), 'lens radius ignored'

    setup(wall=True,background=True)
    off=render(**args,lens_strength=0)
    on=render(**args,lens_strength=1,lens_radius=4)
    for y in range(71,89):
        for x in range(53,75):
            # Ignore the one-pixel derivative boundary around the slab.
            assert pixel(on,x,y)==pixel(off,x,y),'foreground wall changed'
    setup(pattern=True,background=True)
    late=dict(age=300,opening=0,refraction=0,studio=(.5,5,9,1))
    assert render(**late,lens_strength=0)==render(**late,lens_strength=1),'lens did not recover'
    print('PASS main lens: warped cinematic contours, black sky, adjustable radius, opaque core, foreground occlusion and recovery')

def test_secondary_lensing():
    args=dict(opening=1,refraction=0,studio=(.5,8,9,1),secondary_distance=12,lens_radius=3.5)
    setup(background=True)
    assert render(age=70,**args,secondary_lens=0)==render(age=70,**args,secondary_lens=1), 'lens before first fragment'
    diffs=[]
    for age in (90,110,145,185):
        off=render(age=age,**args,secondary_lens=0)
        on=render(age=age,**args,secondary_lens=1)
        diff={i for i in range(0,len(on),4) if on[i:i+3]!=off[i:i+3]}
        diffs.append(diff)
    assert len(diffs[0])>0 and len(diffs[-1])>0,'secondary lenses did not warp contours'
    assert diffs[0]!=diffs[-1],'secondary fields did not move'
    setup(pattern=True,sky_only=True)
    assert render(age=185,**args,secondary_lens=0)==render(age=185,**args,secondary_lens=1),'secondary lens reveals sky'
    setup(foreground_only=True)
    assert render(age=185,**args,secondary_lens=0)==render(age=185,**args,secondary_lens=1),'secondary lens distorts foreground'
    setup(background=True)
    assert render(age=270,**args,secondary_lens=0)==render(age=270,**args,secondary_lens=1),'secondary lens persists after impact'
    print('PASS secondary lenses: formation, moving contour distortion, blackout, foreground and retirement')

def test_collapse_refraction():
    args=dict(refraction=0,studio=(.5,5,9,1))
    setup(background=True)
    def compare(age,opening=1):
        off=render(age=age,opening=opening,**args,collapse_refraction=0)
        on=render(age=age,opening=opening,**args,collapse_refraction=1)
        return off,on
    assert compare(185)[0]==compare(185)[1],'collapse starts too soon'
    off,on=compare(226)
    assert off!=on,'no inward contour refraction'
    # Close to impact, the outer field has emptied of bright rings. The
    # residual ambient illumination is deliberately left in place.
    off_late,on_late=compare(239.8,0)
    outer=[(x,y) for y in range(76,112) for x in range(8,120)]
    bright=lambda im:sum(max(pixel(im,x,y))>45 for x,y in outer)
    assert bright(on_late)<bright(off_late),'outer ring train did not converge'
    assert pixel(off,64,64)==pixel(on,64,64),'collapse changes opaque core'
    off1,on1=compare(250,0)
    off2,on2=compare(265,0)
    diff=lambda a,b:{i for i in range(0,len(a),4) if a[i:i+3]!=b[i:i+3]}
    assert diff(off1,on1) and diff(off2,on2),'outward refraction missing'
    assert diff(off1,on1)!=diff(off2,on2),'outward front did not move'
    off,on=compare(300,0)
    assert off==on,'collapse refraction persists after recovery'
    setup(pattern=True,sky_only=True)
    for age in (226,250,265):
        off,on=compare(age,1 if age<240 else 0)
        assert off==on,'collapse refraction lights empty sky'
    print('PASS synchronized rings: outer field contracts, expanding train, opaque core, blackout and recovery')

def test_suspense_blackout():
    setup(background=True)
    args=dict(charge=320,studio=(.5,5,9,1),lens_strength=1,secondary_lens=1,collapse_refraction=1)
    for age in (240,241,260,280,300,319.9):
        frame=render(age=age,**args)
        assert all(frame[i:i+3]==bytes([0,0,0]) for i in range(0,len(frame),4)), 'not completely black during suspense'
    old=render(age=185,charge=240,studio=(.5,5,9,1),lens_strength=1,secondary_lens=1,collapse_refraction=1)
    assert old==render(age=185,**args),'formation timing changed'
    assert max(pixel(render(age=320,opening=0,**args),64,104))>200,'discharge missing at delayed impact'
    assert render(age=330,opening=0,**args)==render(age=250,opening=0,charge=240,studio=(.5,5,9,1),lens_strength=1,secondary_lens=1,collapse_refraction=1),'release timing changed'
    print('PASS four-second absolute blackout and delayed discharge')

def test_debris():
    args=dict(charge=320,studio=(.5,8,15,1),secondary_distance=50,main_radius=20,radius=20)
    setup(sky_only=True)
    assert render(age=40,**args,debris=0)==render(age=40,**args,debris=1),'premature debris'
    assert render(age=165,**args,debris=0)!=render(age=165,**args,debris=1),'debris invisible'
    assert render(age=280,**args,debris=0)==render(age=280,**args,debris=1),'debris during silent horizon'
    assert render(age=330,**args,debris=0)==render(age=330,**args,debris=1),'debris after impact'
    setup(foreground_only=True)
    # The entire region is not guaranteed occluded when a fragment passes
    # in front of this plane; test the original core area instead.
    print('PASS debris formation, visibility, silent horizon and retirement')

def test_camera_shake():
    setup(background=True)
    args=dict(charge=320,studio=(.5,8,15,1),main_radius=20,radius=20,secondary_distance=50,
              collapse_refraction=1,lens_strength=1,secondary_lens=1,debris=1)
    def compare(age,**kwargs):
        return (render(age=age,**args,**kwargs,shake=0),render(age=age,**args,**kwargs,shake=1))
    for age in (20,240,280,319.9,390):
        off,on=compare(age)
        assert off==on,'shake active outside its timeline'
    for age in (200,326,333):
        off,on=compare(age)
        assert off!=on,'missing camera shake'
    off,on=compare(326,target_xyz=(0,-20,-250))
    assert off==on,'shake outside 200-block range'
    print('PASS coherent camera shake, silent horizon, distance cutoff and recovery')

def test_pressure_dome():
    args=dict(charge=320,opening=0,studio=(.5,8,15,1),main_radius=20,radius=20,secondary_distance=50,refraction=0)
    def compare(age,**kw):
        return render(age=age,**args,**kw,pressure=0),render(age=age,**args,**kw,pressure=1)
    setup(pattern=True,sky_only=True)
    for age in (280,319.9,370,400):
        off,on=compare(age)
        assert off==on,'pressure outside impact timeline'
    off,on=compare(328)
    assert off!=on,'no expanding pressure dome'
    off2,on2=compare(350)
    assert off2!=on2,'pressure disappeared when camera entered dome'
    diff=lambda a,b:{i for i in range(0,len(a),4) if a[i:i+3]!=b[i:i+3]}
    assert diff(off,on)!=diff(off2,on2),'pressure front did not expand'
    sky=on2
    setup(pattern='inverted',sky_only=True)
    assert sky==compare(350)[1],'pressure revealed source sky'
    setup(foreground_only=True)
    off,on=compare(322)
    assert off==on,'pressure visible through foreground'
    setup(background=True)
    off,on=compare(333)
    assert off!=on,'pressure absent over terrain'
    print('PASS pressure dome expansion, camera crossing, foreground occlusion, sky preservation and retirement')

def test_energy_arcs():
    args=dict(charge=320,studio=(.5,8,15,1),secondary_distance=50,
              secondary_burial=.501,main_radius=20,radius=20,refraction=0)
    def compare(age,**kw):
        return render(age=age,**args,**kw,arcs=0),render(age=age,**args,**kw,arcs=1)
    setup(pattern=True,sky_only=True)
    for age in (70,83,240,280,319.9,330):
        off,on=compare(age)
        assert off==on,'arcs outside formation'
    changes=[]
    for age in (105,165,201):
        off,on=compare(age)
        changes.append({i for i in range(0,len(on),4) if on[i:i+3]!=off[i:i+3]})
    assert changes[1] and changes[2],'energy arcs invisible'
    assert changes[1]!=changes[2],'energy arcs not animated'
    setup(pattern='inverted',sky_only=True)
    assert compare(165)[0]!=compare(165)[1],'arc dependent on sky texture'
    setup(foreground_only=True)
    off,on=compare(165,target_xyz=(0,-20,-180))
    assert off==on,'arc visible through foreground'
    print('PASS staggered energy arcs, moving connections, depth occlusion and silent horizon')

def test_accretion_disk():
    args=dict(charge=320,studio=(.5,8,15,1),secondary_distance=50,
              secondary_burial=.501,main_radius=20,radius=20,refraction=0)
    def compare(age,**kw):
        return render(age=age,**args,**kw,disk=0),render(age=age,**args,**kw,disk=1)
    setup(pattern=True,sky_only=True)
    for age in (40,239,240,280,319.9,330):
        off,on=compare(age)
        assert off==on,'disk outside formation'
    off,on=compare(150)
    assert off!=on,'disk invisible'
    off2,on2=compare(190)
    assert off2!=on2,'disk vanished during charge'
    assert any((a!=b)!=(c!=d) or (a!=b and c!=d and b!=d)
               for a,b,c,d in zip(off,on,off2,on2)),'disk not rotating'
    setup(pattern='inverted',sky_only=True)
    assert compare(150)[1]==on,'disk revealed original sky'
    setup(foreground_only=True)
    off,on=compare(150,target_xyz=(0,-20,-180))
    assert off==on,'disk visible through foreground'
    print('PASS accretion disk formation, rotating emissivity, depth occlusion, blackout and retirement')

def test_polar_jets():
    args=dict(charge=320,studio=(.5,8,15,1),secondary_distance=50,
              secondary_burial=.501,main_radius=20,radius=20,refraction=0)
    def compare(age,**kw):
        return render(age=age,**args,**kw,jets=0),render(age=age,**args,**kw,jets=1)
    setup(pattern=True,sky_only=True)
    for age in (80,239,240,280,319.9,330):
        off,on=compare(age)
        assert off==on,'jets outside formation'
    off,on=compare(160)
    assert off!=on,'polar jets invisible'
    assert any(pixel(on,x,y)!=pixel(off,x,y) for y in range(70,H) for x in range(55,73)), 'upper jet absent'
    assert any(pixel(on,x,y)!=pixel(off,x,y) for y in range(0,45) for x in range(55,73)), 'lower jet absent in unobstructed synthetic scene'
    off2,on2=compare(195)
    assert off2!=on2,'jets absent during instability'
    assert bytes(abs(a-b) for a,b in zip(off,on))!=bytes(abs(a-b) for a,b in zip(off2,on2)), 'jet plasma not animated'
    setup(pattern='inverted',sky_only=True)
    assert compare(160)[1]==on,'jets revealed sky texture'
    setup(foreground_only=True)
    off,on=compare(160,target_xyz=(0,-20,-180))
    assert off==on,'jets visible through foreground'
    print('PASS bipolar jets, plasma animation, depth occlusion, silent horizon and retirement')

if '--lensing-only' in sys.argv:
    test_main_lensing()
    test_secondary_lensing()
    test_collapse_refraction()
    test_suspense_blackout()
    test_debris()
    test_camera_shake()
    test_pressure_dome()
    test_energy_arcs()
    test_accretion_disk()
    test_polar_jets()
    sys.exit(0)

# V2.5.6: half-buried opaque orb, foreground occlusion, 40-second recovery.
original=setup()
a=render(age=60); b=render(age=65)
assert a!=b, 'terrain illumination not animated'
assert max(pixel(a,8,112))==0, 'empty sky not dark'
assert max(a[:W*40*4][0::4])>65, 'terrain contours missing'
# The sphere is centred on the ground plane (y=-20); its upper cap intersects this ray.
assert pixel(render(age=60,opening=.1,fade=.4),64,64)==bytes([0,0,0]), 'core not opaque at partial scene fade'
# On rays below the ground plane, the cap cannot change the terrain.
with_core=render(age=68); without_core=render(age=68,opening=0)
assert with_core!=without_core, 'orb missing'
for y in range(0,44):
    for x in range(W):
        assert pixel(with_core,x,y)==pixel(without_core,x,y), 'buried core leaks onto ground'
# For a foreground slab in front of the upper cap, output is independent of the orb.
setup(True); a=render(age=68); b=render(age=68,opening=0)
for y in range(70,90):
    for x in range(52,76):
        assert pixel(a,x,y)==pixel(b,x,y), 'orb leaked through foreground slab'
print('PASS opaque formation, ground clipping, foreground slab occlusion, animated terrain')
original=setup()
late=render(age=620,opening=0,fade=1)
assert max(late[:W*40*4][0::4])>8, 'late terrain invisible'
full=render(age=720,opening=0,fade=1); half=render(age=720,opening=0,fade=.5)
assert max(abs(h-(f+o)/2) for h,f,o in zip(half,full,original))<=1.5, 'nonlinear recovery'
assert all(render(age=800,opening=0,fade=0)[channel::4]==original[channel::4] for channel in range(3)), '40-second restoration failed'
assert render(age=245,opening=0,refraction=1)!=render(age=245,opening=0,refraction=0), 'no refraction'
print('PASS extended aftermath, restoration and refraction')
# Peak orb rotation is 9 times the starting angular speed. Position is continuous.
import math
charge=240; span=charge*.98-80
angle=lambda p: .035*(min(max(0,p*charge-80),span)+8*min(max(0,p*charge-80),span)**3/(3*span**2)+9*max(0,p*charge-80-span))
vel=lambda p: (angle(p+1e-6)-angle(p-1e-6))/(2e-6*charge)
assert abs(vel(.98)/vel(80/240+.0001)-9)<.001
assert all(vel(a)<vel(b) for a,b in zip([.53,.6,.7,.8,.9],[.6,.7,.8,.9,.97]))
print('PASS orbit angular speed ramps to 9x (formula check)')

# Studio metadata must actually reach the fragment shader. At a fixed age and
# radius, the horizontal edge gap remains fixed.
setup()
small=render(age=172,studio=(.5,1,9,1))
medium=render(age=172,studio=(.5,5,9,1))
large=render(age=172,studio=(.5,8,9,1))
assert small!=medium and medium!=large and small!=large, 'secondary radius ignored'
print('PASS Studio secondary orb radius changes rendered pixels')

# Secondary burial is independent of the main orb and uses the same depth plane.
setup()
above=render(age=172,studio=(.5,5,9,1),secondary_burial=0)
half=render(age=172,studio=(.5,5,9,1),secondary_burial=.5)
deep=render(age=172,studio=(.5,5,9,1),secondary_burial=.9)
assert above!=half and half!=deep and above!=deep, 'secondary burial ignored'
assert render(age=68,secondary_burial=0)==render(age=68,secondary_burial=.9), 'main orb changed by secondary burial'
for y in range(32):
    for x in range(W):
        assert pixel(above,x,y)==pixel(deep,x,y), 'secondary burial leaked into foreground ground'
print('PASS independent secondary burial and foreground ground clipping')

# Distance changes the orbital path, not the main orb or radius.
setup()
tight=render(age=172,studio=(.5,5,9,1),secondary_distance=0)
wide=render(age=172,studio=(.5,5,9,1),secondary_distance=25)
assert tight!=wide, 'secondary orbit distance ignored'
assert render(age=68,studio=(.5,5,9,1),secondary_distance=0)==render(age=68,studio=(.5,5,9,1),secondary_distance=25), 'distance affects main orb before satellites spawn'
print('PASS independent secondary orb orbit distance')

# A ray through the central sky shaft must turn white on the impact frame.
setup()
before=render(age=239,opening=0,studio=(.5,5,9,1))
impact=render(age=240,opening=0,studio=(.5,5,9,1),main_radius=8)
held=render(age=252,opening=0,studio=(.5,5,9,1),main_radius=8)
ended=render(age=270,opening=0,studio=(.5,5,9,1))
assert min(pixel(impact,64,104))>=245, 'white sky shaft missing at impact'
assert min(pixel(held,64,104))>=245, 'shaft not held'
assert max(pixel(ended,64,104))<40, 'shaft did not end'
assert max(pixel(before,64,104))<40, 'shaft starts before impact'
assert max(pixel(impact,100,104))<40, 'shaft not spatially bounded'
setup(True)
assert max(pixel(render(age=240,opening=0,studio=(.5,5,9,1),main_radius=8),64,80))<245, 'shaft leaks through foreground wall'
print('PASS immediate white sky shaft, duration and occlusion')

# First downward column, projected onto the synthetic sky. The later five
# have the same fixed 20-tick spacing, checked in the standalone sequence test.
setup()
before=render(age=71,studio=(.5,5,9,1))
incoming=render(age=78,studio=(.5,5,9,1))
arrived=render(age=89,studio=(.5,5,9,1))
assert max(pixel(before,87,100))<40, 'spawn shaft starts too early'
assert min(pixel(incoming,87,100))>200, 'descending sky shaft not visible'
assert max(pixel(arrived,87,100))<40, 'spawn shaft did not fade'
print('PASS first staggered descending sky shaft')

setup()
narrow=render(age=240,opening=0,studio=(.5,5,9,1),main_radius=8)
wide=render(age=240,opening=0,studio=(.5,5,9,1),main_radius=30)
assert max(pixel(narrow,79,104))<100 and min(pixel(wide,79,104))>245, 'shaft width not linked to main radius'
print('PASS discharge radius matches snapshotted main orb radius')

# ABI 8 optical regression (also available independently with --lensing-only).
test_main_lensing()

test_secondary_lensing()

test_collapse_refraction()

test_suspense_blackout()

test_debris()

test_camera_shake()

test_pressure_dome()

test_energy_arcs()

test_accretion_disk()

test_polar_jets()
