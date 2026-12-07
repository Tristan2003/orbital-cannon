#!/usr/bin/env python3
"""Optional Linux/Mesa EGL smoke test. No Minecraft or RenderPearl dependency.
Compiles/links real GLSL, draws a coloured quad, checks animation and camera wrapping.
"""
import ctypes as C
import os, pathlib, struct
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
surf=pbuffer(D,config,(I*5)(0x3057,64,0x3056,64,0x3038))
ctx=context(D,config,None,(I*7)(0x3098,3,0x30FB,3,0x30FD,1,0x3038))
assert surf and ctx and current(D,surf,surf,ctx), 'EGL context failed'
def gl(name,ret,*args): return bind(G,'gl'+name,ret,*args)
print('GL:',gl('GetString',S,U)(0x1F02).decode(),gl('GetString',S,U)(0x1F01).decode())
create=gl('CreateShader',U,U); source=gl('ShaderSource',None,U,I,C.POINTER(S),C.POINTER(I)); compile=gl('CompileShader',None,U)
get=gl('GetShaderiv',None,U,U,C.POINTER(I)); log=gl('GetShaderInfoLog',None,U,I,C.POINTER(I),P)
root=pathlib.Path(__file__).resolve().parents[1]/'src/main/resources/assets/orbitalcannon/shaders/core'
shaders=[]
for ext,kind in [('vsh',0x8B31),('fsh',0x8B30)]:
    code=(root/f'railgun_plasma.{ext}').read_bytes(); sid=create(kind); text=S(code); source(sid,1,C.byref(text),None); compile(sid); ok=I();get(sid,0x8B81,C.byref(ok)); msg=C.create_string_buffer(4096); log(sid,4096,None,msg); assert ok.value, msg.value.decode();print('PASS compile',ext);shaders.append(sid)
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
upload(ubo,proj,identity)
vao=U();gl('GenVertexArrays',None,I,C.POINTER(U))(1,C.byref(vao));gl('BindVertexArray',None,U)(vao.value)
vbo=makebuf(0x8892); verts=[]
for x,y in [(-1,-1),(1,-1),(1,1),(-1,-1),(1,1),(-1,1)]: verts.extend([x,y,0,.86,.12,.70,.8])
upload(0x8892,vbo,verts)
for index,size,offset in [(0,3,0),(1,4,12)]:
    gl('EnableVertexAttribArray',None,U)(index);gl('VertexAttribPointer',None,U,I,U,C.c_ubyte,I,P)(index,size,0x1406,0,28,P(offset))
gl('Viewport',None,I,I,I,I)(0,0,64,64)
clear=gl('Clear',None,U);draw=gl('DrawArrays',None,U,I,I); read=gl('ReadPixels',None,I,I,I,I,U,U,P)
def render(t,quality=4,anchor=0,scale=1):
    tex=identity.copy();tex[0]=quality;tex[5]=scale;tex[12]=anchor;tex[15]=t
    upload(ubo,dyn,identity+tex+[1,1,1,1]+[0,0,0,0]);clear(0x4000);draw(4,0,6)
    pixels=(C.c_ubyte*(64*64*4))();read(0,0,64,64,0x1908,0x1401,C.cast(pixels,P));assert gl('GetError',U)()==0;return bytes(pixels)
for scale in [1,5,8]:
    for quality in range(1,5):
        a=render(.25,quality,0,scale);b=render(.75,quality,0,scale);c=render(.25,quality,256,scale);d=render(256.25,quality,0,scale)
        assert any(a[2::4]),'blank render';assert a!=b,'animation did not change pixels'
        # Floating point interpolation/driver rounding can differ by a few quantization steps.
        for test in [c,d]: assert sum(abs(x-y) for x,y in zip(a,test))/len(a)<1.5,'wrap discontinuity'
        print(f'PASS animated draw and wrap: quality={quality} scale={scale}')
