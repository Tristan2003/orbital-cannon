#!/usr/bin/env python3
"""Generate original Event Horizon item textures and audio. Requires Pillow, numpy, ffmpeg."""
from pathlib import Path
from PIL import Image, ImageDraw
import numpy as np, math, json, subprocess, tempfile, wave
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/orbitalcannon'
T=ROOT/'textures/item/fx'; T.mkdir(parents=True,exist_ok=True)
N=128; Y,X=np.mgrid[:N,:N]; x=(X+.5-N/2)/(N/2);y=(Y+.5-N/2)/(N/2); r=np.hypot(x,y);a=np.arctan2(y,x)
rng=np.random.default_rng(407); stars=[(int(xx),int(yy),int(v)) for xx,yy,v in zip(rng.integers(3,N-3,160),rng.integers(3,N-3,160),rng.integers(60,215,160)) if r[yy,xx]<.73]
def mk(rgb,alpha):return Image.fromarray(np.uint8(np.clip(np.dstack((*rgb,alpha)),0,255)),'RGBA')
frames=12
sheet=Image.new('RGBA',(N,N*frames))
for k in range(frames):
    t=2*math.pi*k/frames
    wob=.018*np.sin(a*7+t)+.011*np.sin(a*13-t*2); edge=.77+wob
    dark=r<edge; band=np.exp(-((r-edge)/.045)**2); halo=np.exp(-((r-edge)/.10)**2)
    spiral=(.5+.5*np.sin(a*6-r*29+t))**8; veins=spiral*np.exp(-((r-.84)/.11)**2)
    # Opaque central star field, with a violet/gold turbulent lip.
    cloud=(.5+.5*np.sin(a*4+r*14-t))**3*np.exp(-((r-.61)/.13)**2)
    R=np.where(dark,7+32*cloud,0)+150*band+75*halo+100*veins
    G=np.where(dark,3+5*cloud,0)+90*band+8*halo+65*veins
    B=np.where(dark,15+70*cloud,0)+220*band+105*halo+65*veins
    alpha=np.where(dark,255,np.where(r<.98,np.clip(255*(.84*band+.42*halo+.35*veins),0,255),0))
    im=mk((R,G,B),alpha).copy();pix=im.load()
    for xx,yy,v in stars:
        if r[yy,xx]<edge[yy,xx]-.04:pix[xx,yy]=(v,v//2,min(255,v+50),255)
    sheet.paste(im,(0,k*N))
sheet.save(T/'rift_disk.png');(T/'rift_disk.png.mcmeta').write_text(json.dumps({'animation':{'frametime':3,'interpolate':True}}))
# Angular sigil; transparent middle, warm gilded runes and dark-purple edge.
ring=np.exp(-((r-.80)/.015)**2)+.8*np.exp(-((r-.68)/.013)**2)
marks=np.exp(-((r-.88)/.06)**2)*np.maximum(0,np.cos(8*a))**28
teeth=np.exp(-((r-.74)/.027)**2)*np.maximum(0,np.cos(24*a))**12
intensity=np.clip(ring+marks+teeth,0,1)
mk((255*intensity,145*intensity,80*intensity+70*teeth),255*intensity).save(T/'rift_ring.png')
# Singularity sprite for crossed planes, crisp luminous rim and opaque centre.
edge=np.exp(-((r-.43)/.04)**2);halo=np.exp(-((r-.43)/.17)**2); rays=(.5+.5*np.cos(a*5+r*16))**7*np.exp(-((r-.66)/.18)**2)
mk((10+235*edge+100*halo+80*rays,3+210*edge+20*halo+20*rays,18+160*edge+175*halo+120*rays),np.where(r<.39,255,np.clip(255*(edge+.65*halo+.4*rays),0,255))).save(T/'rift_seed.png')
# Item icon is a new black/gold/violet tuning key, not the old remote.
remote=Image.new('RGBA',(32,32));d=ImageDraw.Draw(remote)
d.polygon([(4,27),(7,30),(20,17),(17,14)],fill='#191020',outline='#99704c',width=1)
d.polygon([(7,26),(9,27),(19,17),(17,16)],fill='#8e517d')
d.polygon([(11,13),(17,4),(24,2),(29,7),(29,14),(21,21),(15,19)],fill='#24132e',outline='#f5bb65',width=2)
d.ellipse((16,5,26,15),fill='#7d2bc6',outline='#ffc46e',width=1);d.ellipse((19,8,23,12),fill='#fff0dd');d.line([(13,13),(17,18),(23,17)],fill='#d55dff',width=1)
remote.save(ROOT/'textures/item/orbital_remote.png');(ROOT/'textures/item/orbital_remote.png.mcmeta').unlink(missing_ok=True)
for name,template in [('rift_disk','fx_ring'),('rift_ring','fx_ring'),('rift_seed','fx_orb')]:
    model=json.loads((ROOT/f'models/item/{template}.json').read_text());model['textures']={'0':f'orbitalcannon:item/fx/{name}','particle':f'orbitalcannon:item/fx/{name}'}
    (ROOT/f'models/item/fx_{name}.json').write_text(json.dumps(model,indent=2));(ROOT/f'items/fx_{name}.json').write_text(json.dumps({'model':{'type':'minecraft:model','model':f'orbitalcannon:item/fx_{name}'}}))
# New audio: low resonant opening, heartbeat lock, gravitational drone, implosion and boom.
sr=44100
for name,dur in [('charge_whine',11.5),('beam_hum',3.8),('lock_beep',.85),('strike_blast',4.6)]:
    t=np.arange(int(sr*dur))/sr; noise=rng.normal(0,1,t.size)
    # Smooth noise for texture, not a harsh white-noise wall.
    low=np.convolve(noise,np.ones(64)/64,mode='same')
    if name=='charge_whine':
        env=np.minimum(1,t/.7)*np.minimum(1,(dur-t)/.7);s=(.35*np.sin(2*np.pi*(29*t+1.3*t*t))+.18*np.sin(2*np.pi*(57*t+2.6*t*t))+.10*np.sin(2*np.pi*(115*t+3*t*t))*(.5+.5*np.sin(2*np.pi*1.3*t))+.32*low)*env
    elif name=='beam_hum':s=(.33*np.sin(2*np.pi*35*t)+.15*np.sin(2*np.pi*69*t)+.10*np.sin(2*np.pi*105*t))*(.6+.4*np.sin(2*np.pi*.8*t))*np.minimum(1,t/.15)*np.minimum(1,(dur-t)/.6)
    elif name=='lock_beep':s=.45*np.sin(2*np.pi*(220*t-60*t*t))*np.exp(-5*t)*np.minimum(1,t/.012)+.20*np.sin(2*np.pi*440*t)*np.exp(-8*t)*np.minimum(1,t/.01)
    else:
        s=(.60*np.sin(2*np.pi*(78*t-18*(1-np.exp(-t))))+.28*np.sin(2*np.pi*32*t)) * np.exp(-1.6*t)*np.minimum(1,t/.008)+.60*low*np.exp(-1.1*t)+.14*noise*np.exp(-14*t)
        s*=np.minimum(1,(dur-t)/.5)
    s=np.tanh(s)*.88
    with tempfile.TemporaryDirectory() as td:
        w=Path(td)/'x.wav'
        with wave.open(str(w),'wb') as f:f.setparams((1,2,sr,0,'NONE','not compressed'));f.writeframes(np.int16(s*32767).tobytes())
        subprocess.run(['ffmpeg','-loglevel','error','-y','-i',str(w),'-c:a','libvorbis','-q:a','5',str(ROOT/f'sounds/{name}.ogg')],check=True)
