#!/usr/bin/env python3
"""Headless Mesa compile/link test for the celestial radiance shader."""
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
    code=(root/f'celestial_radiance.{ext}').read_bytes();
    if zero_to_one: code=code.replace(b"#version 330\n",b"#version 330\n#define RENDERPEARL_DEPTH_IS_ZERO_TO_ONE 1\n",1)
    sid=create(kind); text=S(code); source(sid,1,C.byref(text),None); compile(sid); ok=I();get(sid,0x8B81,C.byref(ok)); msg=C.create_string_buffer(4096); log(sid,4096,None,msg); assert ok.value, msg.value.decode();print('PASS compile',ext);shaders.append(sid)
program=gl('CreateProgram',U)(); attach=gl('AttachShader',None,U,U)
for sid in shaders: attach(program,sid)
gl('LinkProgram',None,U)(program); ok=I();gl('GetProgramiv',None,U,U,C.POINTER(I))(program,0x8B82,C.byref(ok));msg=C.create_string_buffer(4096);gl('GetProgramInfoLog',None,U,I,C.POINTER(I),P)(program,4096,None,msg);assert ok.value,msg.value.decode();print('PASS link')
gl('UseProgram',None,U)(program)
assert gl('GetError',U)()==0
for name in (b'DynamicTransforms',b'Projection'):
    assert gl('GetUniformBlockIndex',U,U,S)(program,name)!=0xffffffff, name
print('PASS celestial radiance program and required uniform blocks')
