#!/usr/bin/env python3
"""Generate original Sponge v2 schematics and corresponding vanilla build functions.
Schematic block names intentionally use vanilla 1.21-era blocks; no modded block IDs.
"""
from pathlib import Path
import gzip, struct, math, collections
R=Path(__file__).resolve().parents[1]; S=R/'schematics'; F=R/'src/main/resources/data/orbitalcannon/function/build'; S.mkdir(exist_ok=True);F.mkdir(parents=True,exist_ok=True)
# Relative coordinate system: foundation at Y=0, centre X=Z=0.
B='minecraft:'
def anchor():
    b={}
    def set(x,y,z,id):b[x,y,z]=B+id
    for x in range(-8,9):
        for z in range(-8,9):
            if abs(x)+abs(z)>12:continue
            set(x,0,z,'polished_blackstone_bricks' if (abs(x)+abs(z)>=10) else 'polished_deepslate')
            if x==0 or z==0:set(x,0,z,'gilded_blackstone' if (abs(x)+abs(z))%2==0 else 'polished_blackstone')
    for x in range(-8,9):
        for z in range(-8,9):
            r=math.hypot(x,z)
            if 5.8<=r<=6.6:set(x,0,z,'crying_obsidian')
            if 7.2<=r<=7.8:set(x,0,z,'gold_block' if (x+z)%4==0 else 'blackstone')
    set(0,1,0,'lodestone')
    for x,z in [(4,0),(-4,0),(0,4),(0,-4)]:
        set(x,1,z,'crying_obsidian');set(x,2,z,'amethyst_block');set(x,3,z,'sea_lantern');set(x,4,z,'tinted_glass')
        # radial retaining pylons: leave the lodestone accessible from diagonals
        sx=0 if x==0 else (1 if x>0 else -1);sz=0 if z==0 else (1 if z>0 else -1)
        set(x+sx,1,z+sz,'polished_blackstone_bricks');set(x+2*sx,1,z+2*sz,'chiseled_polished_blackstone')
    for x,z in [(5,5),(-5,5),(5,-5),(-5,-5)]:
        set(x,1,z,'polished_blackstone_bricks');set(x,2,z,'gilded_blackstone');set(x,3,z,'amethyst_block');set(x,4,z,'crying_obsidian');set(x,5,z,'sea_lantern')
    return b
def observatory():
    b={}
    def set(x,y,z,id):b[x,y,z]=B+id
    for x in range(-12,13):
        for z in range(-8,9):
            if abs(x)+abs(z)>17:continue
            set(x,0,z,'polished_deepslate' if (x+z)%2 else 'deepslate_tiles')
            if abs(x)+abs(z)==17 or abs(x)==12 or abs(z)==8:set(x,0,z,'gilded_blackstone')
    # open viewing deck, two matching observatory towers and a canopy that leaves the sky visible
    for x in (-9,9):
        for z in (-5,5):
            for dx in (-1,0,1):
                for dz in (-1,0,1):set(x+dx,1,z+dz,'polished_blackstone_bricks')
            for y in range(2,7):set(x,y,z,'crying_obsidian' if y in (2,6) else 'polished_blackstone_bricks')
            set(x,7,z,'sea_lantern');set(x,8,z,'tinted_glass')
    for x in range(-9,10):
        if x%3==0:set(x,1,7,'sea_lantern')
        else:set(x,1,7,'polished_blackstone_bricks')
    for x in range(-6,7):
        set(x,1,-5,'polished_blackstone_bricks');set(x,2,-5,'tinted_glass')
    for x in range(-3,4):set(x,0,0,'gilded_blackstone')
    return b
# NBT binary serializer, Sponge schematic version 2 (big endian, gzip).
def utf(s):s=s.encode();return struct.pack('>H',len(s))+s
def tag(t,k,data):return bytes([t])+utf(k)+data
def i(n):return struct.pack('>i',n)
def sh(n):return struct.pack('>h',n)
def compound(parts):return b''.join(parts)+b'\0'
def varint(v):
    o=bytearray()
    while v>=128:o.append((v&127)|128);v>>=7
    o.append(v);return bytes(o)
def write(name,blocks,desc):
    lo=[min(p[j] for p in blocks) for j in range(3)];hi=[max(p[j] for p in blocks) for j in range(3)];w,h,l=[hi[j]-lo[j]+1 for j in range(3)]
    palette={B+'air':0};palette.update({v:j+1 for j,v in enumerate(sorted(set(blocks.values())))})
    data=b''.join(varint(palette[blocks.get((x,y,z),B+'air')]) for y in range(lo[1],hi[1]+1) for z in range(lo[2],hi[2]+1) for x in range(lo[0],hi[0]+1))
    root=compound([tag(3,'Version',i(2)),tag(3,'DataVersion',i(3953)),tag(2,'Width',sh(w)),tag(2,'Height',sh(h)),tag(2,'Length',sh(l)),tag(11,'Offset',i(3)+b''.join(i(v) for v in lo)),tag(3,'PaletteMax',i(len(palette))),tag(10,'Palette',compound([tag(3,k,i(v)) for k,v in palette.items()])),tag(7,'BlockData',i(len(data))+data),tag(9,'BlockEntities',bytes([10])+i(0)),tag(9,'Entities',bytes([10])+i(0))])
    with gzip.open(S/(name+'.schem'),'wb') as f:f.write(tag(10,'Schematic',root))
    # Functions only place non-air blocks (unlike a full schematic paste). Run in an empty area.
    def coord(n):return '~' if n==0 else f'~{n}'
    lines=['# '+desc,'# Origin is centre of foundation. Places non-air blocks; use a clear area.']
    lines += [f'setblock {coord(x)} {coord(y)} {coord(z)} {v}' for (x,y,z),v in sorted(blocks.items(),key=lambda p:(p[0][1],p[0][2],p[0][0]))]
    (F/(name+'.mcfunction')).write_text('\n'.join(lines)+'\n')
    (S/(name+'-materials.txt')).write_text(f'{desc}\nSize: {w} x {h} x {l} (X x Y x Z)\nNon-air blocks: {len(blocks)}\n\n'+''.join(f'{n:4}  {k}\n' for k,n in sorted(collections.Counter(blocks.values()).items())))
    # compact layer blueprint, exact coordinates and material key
    alphabet='123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ';key={k:alphabet[j] for j,k in enumerate(sorted(set(blocks.values())))}
    (S/(name+'-layers.txt')).write_text(f'{desc}\nX {lo[0]}..{hi[0]}, Z {lo[2]}..{hi[2]}; north is first row (negative Z).\n. = air\n'+''.join(f'{v} = {k}\n' for k,v in key.items())+'\n'+''.join(f'Y = {y}\n'+''.join(''.join(key.get(blocks.get((x,y,z)),'.') for x in range(lo[0],hi[0]+1))+'\n' for z in range(lo[2],hi[2]+1))+'\n' for y in range(lo[1],hi[1]+1)))
    print(name, w,h,l,len(blocks),'blocks',len(data),'palette bytes')
    return blocks
A=write('rift_anchor',anchor(),'Rift Anchor — functional five-block resonance circuit plus ornamental frame')
O=write('rift_observatory',observatory(),'Rift Observatory — remote viewing deck (decorative, not a required machine)')
assert A[0,1,0]==B+'lodestone' and all(A[x,1,z]==B+'crying_obsidian' for x,z in [(4,0),(-4,0),(0,4),(0,-4)])
try:
    from PIL import Image, ImageDraw, ImageFont
except ImportError: raise SystemExit(0)
colors={'polished_blackstone_bricks':(46,43,55),'polished_deepslate':(74,77,86),'deepslate_tiles':(52,55,65),'gilded_blackstone':(132,92,43),'polished_blackstone':(49,43,58),'crying_obsidian':(88,40,142),'gold_block':(225,175,58),'blackstone':(37,32,44),'lodestone':(183,169,151),'amethyst_block':(158,101,216),'sea_lantern':(188,239,231),'tinted_glass':(68,52,91),'chiseled_polished_blackstone':(95,78,91)}
for name,blocks,title in [('rift_anchor',A,'RIFT ANCHOR'),('rift_observatory',O,'RIFT OBSERVATORY')]:
    im=Image.new('RGB',(1000,780),'#100c1a');d=ImageDraw.Draw(im)
    unit=15; ox=500; oy=372
    def pt(x,y,z):return (ox+(x-z)*unit,oy+(x+z)*unit*.53-y*unit*1.12)
    def shade(rgb,k):return tuple(int(v*k) for v in rgb)
    for (x,y,z),b in sorted(blocks.items(),key=lambda e:(sum(e[0]),e[0][1])):
        c=colors[b.split(':')[1]]
        if (x,y+1,z) not in blocks:d.polygon([pt(x,y+1,z),pt(x+1,y+1,z),pt(x+1,y+1,z+1),pt(x,y+1,z+1)],fill=c,outline=shade(c,.70))
        if (x+1,y,z) not in blocks:d.polygon([pt(x+1,y,z),pt(x+1,y+1,z),pt(x+1,y+1,z+1),pt(x+1,y,z+1)],fill=shade(c,.65),outline=shade(c,.45))
        if (x,y,z+1) not in blocks:d.polygon([pt(x,y,z+1),pt(x,y+1,z+1),pt(x+1,y+1,z+1),pt(x+1,y,z+1)],fill=shade(c,.82),outline=shade(c,.55))
    try: big=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',36);small=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',19)
    except OSError: big=small=ImageFont.load_default()
    d.text((40,38),'EVENT HORIZON  /  BUILD BLUEPRINT',font=small,fill='#dba96c');d.text((40,68),title,font=big,fill='#f0ddcb');d.line((40,125,960,125),fill='#57426b',width=2)
    d.text((40,700),f'{len(blocks)} placed blocks  |  Isometric schematic preview',font=small,fill='#dbbce9');d.text((40,730),'Exact layer plans and materials included. Colours are illustrative.',font=small,fill='#b2a8b9');im.save(S/(name+'-preview.png'))
