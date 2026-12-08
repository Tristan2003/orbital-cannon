#!/usr/bin/env python3
"""Headless depth-aware celestial refraction pixel regression."""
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
    code=(root/f'celestial_refraction.{ext}').read_bytes();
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
# One optical proxy centered at world (0,0,-12), radius 0.8, full power.
import math
verts=[]
for u,v in [(0,0),(1,0),(1,1),(0,0),(1,1),(0,1)]:
    verts.extend([0,0,-12,u,v,math.sqrt(.8/8.),1])
upload(0x8892,vbo,verts)
upload(ubo,dyn,identity+identity+[1,1,1,1]+[0,0,0,0])
def setup(foreground=False,sky=False,slab=False):
    colors=[];depth=[]
    for y in range(H):
        for x in range(W):
            colors.extend([235,55,25,255] if (x//3+y//5)%2 else [24,190,230,255])
            distance=5. if foreground or (slab and x<64) else 40.
            ndc=-proj_a+proj_b/distance
            depth.append(0. if sky else ndc if zero_to_one else (ndc+1.)*.5)
    active(0x84C0);bindtex(0x0DE1,textures[0])
    rgb=(C.c_ubyte*len(colors))(*colors);teximage(0x0DE1,0,0x8058,W,H,0,0x1908,0x1401,C.cast(rgb,P))
    active(0x84C1);bindtex(0x0DE1,textures[1])
    dd=(F*len(depth))(*depth);teximage(0x0DE1,0,0x822E,W,H,0,0x1903,0x1406,C.cast(dd,P))
def render():
    gl('ClearColor',None,F,F,F,F)(0,0,0,0)
    gl('Clear',None,U)(0x4000);gl('DrawArrays',None,U,I,I)(4,0,6)
    pixels=(C.c_ubyte*(W*H*4))()
    gl('ReadPixels',None,I,I,I,I,U,U,P)(0,0,W,H,0x1908,0x1401,C.cast(pixels,P))
    assert gl('GetError',U)()==0
    return bytes(pixels)
def alpha(im,x,y):return im[(y*W+x)*4+3]
def count(im):return sum(im[i]>0 for i in range(3,len(im),4))
setup();im=render()
assert count(im)>0,'background optical field missing'
assert alpha(im,64,64)==0,'core overwritten'
assert alpha(im,0,0)==0,'unbounded field'
# Verify actual displaced RGB, not just a tint or opacity.
changed=0
for y in range(H):
    for x in range(W):
        if alpha(im,x,y)>0:
            expected=bytes([235,55,25] if (x//3+y//5)%2 else [24,190,230])
            if im[(y*W+x)*4:(y*W+x)*4+3]!=expected:changed+=1
assert changed>0,'scene texture did not move'
setup(foreground=True);assert count(render())==0,'foreground warped'
setup(sky=True);assert count(render())>0,'sky lens absent'
setup(slab=True);slab=render()
assert all(alpha(slab,x,y)==0 for x in range(64) for y in range(H)),'foreground slab distorted'
assert count(slab)>0,'rear background missing'
print('PASS celestial refraction: source RGB displacement, dark core, bounded field, sky, foreground occlusion')
