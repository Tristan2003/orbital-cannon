"""Round-trip the live GeckoLib Eden Apple through a dedicated design workspace.
Export never changes runtime resources. Import validates and backs up before replacing.
"""
import argparse, hashlib, json, math, shutil, struct, zlib
from datetime import datetime, timezone
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/orbitalcannon'
FILES={
    'eden_apple.geo.json':'geckolib/models/item/eden_apple.geo.json',
    'eden_apple.animation.json':'geckolib/animations/item/eden_apple.animation.json',
    'eden_apple.png':'textures/item/eden_apple.png',
    'eden_apple.display.json':'models/item/eden_apple.json',
}
REQUIRED={'eden.idle','eden.switch','eden.attack','eden.charge'}
def read_json(path):
    if path.stat().st_size>8_000_000:raise ValueError(f'JSON too large: {path}')
    return json.loads(path.read_text(encoding='utf-8-sig'))
def validate(folder):
    geo=read_json(folder/'eden_apple.geo.json')['minecraft:geometry']
    if len(geo)!=1:raise ValueError('Expected exactly one geometry')
    desc=geo[0]['description'];bones=geo[0]['bones']
    if desc['identifier']!='geometry.eden_apple':raise ValueError('Keep geometry.eden_apple identifier')
    names={b['name'] for b in bones}
    if len(names)!=len(bones) or not 1<=len(bones)<=128:raise ValueError('Duplicate or excessive bones')
    parent={b['name']:b.get('parent') for b in bones}
    for name in names:
        seen=set();n=name
        while n is not None:
            if n not in names or n in seen:raise ValueError('Missing parent or cyclic hierarchy')
            seen.add(n);n=parent[n]
    count=0
    for b in bones:
        if 'poly_mesh' in b:raise ValueError('Use the Blender preview route for polygon meshes')
        for cube in b.get('cubes',[]):
            count+=1
            for key in ('origin','size','rotation','pivot'):
                if key not in cube:continue
                vec=cube[key]
                if len(vec)!=3 or not all(isinstance(x,(int,float)) and math.isfinite(x) for x in vec):raise ValueError('Invalid cube vector')
                if key=='size' and any(x<0 for x in vec):raise ValueError('Negative cube size')
    if not 1<=count<240:raise ValueError('Current runtime budget: 1–239 cubes')
    animations=read_json(folder/'eden_apple.animation.json')['animations']
    if set(animations)!=REQUIRED:raise ValueError('Keep all four current animation names: '+', '.join(sorted(REQUIRED)))
    for anim in animations.values():
        if not set(anim.get('bones',{}))<=names:raise ValueError('Animation refers to a missing bone')
        length=anim.get('animation_length',0)
        if not isinstance(length,(int,float)) or not math.isfinite(length) or not 0<length<=60:raise ValueError('Invalid animation length')
    texture=(folder/'eden_apple.png').read_bytes()
    if len(texture)>8_000_000 or texture[:8]!=b'\x89PNG\r\n\x1a\n':raise ValueError('Expected bounded PNG texture')
    w,h=struct.unpack('>II',texture[16:24])
    if (w,h)!=(desc['texture_width'],desc['texture_height']) or not 1<=w<=2048 or not 1<=h<=2048:raise ValueError('Texture size does not match geometry or exceeds 2048')
    i=8;end=False
    while i<len(texture):
        if i+12>len(texture):raise ValueError('Truncated PNG')
        size=struct.unpack('>I',texture[i:i+4])[0];kind=texture[i+4:i+8];data=texture[i+8:i+8+size]
        if i+12+size>len(texture) or zlib.crc32(kind+data)!=struct.unpack('>I',texture[i+8+size:i+12+size])[0]:raise ValueError('Invalid PNG CRC')
        i+=12+size
        if kind==b'IEND':end=True;break
    if not end or i!=len(texture):raise ValueError('Missing PNG end')
    # Display data is optional; keep live defaults if not provided.
    display=folder/'eden_apple.display.json'
    if display.exists():
        model=read_json(display)
        for context,v in model.get('display',{}).items():
            for k in ('rotation','translation','scale'):
                if k in v and (len(v[k])!=3 or any(not isinstance(x,(int,float)) or not math.isfinite(x) for x in v[k])):raise ValueError(f'Bad display {context}/{k}')
            if any(x<=0 or x>4 for x in v.get('scale',[1,1,1])):raise ValueError('Invalid display scale')
    print(f'Validated {len(bones)} bones, {count} cubes, {len(animations)} animations, {w}x{h} texture')
def export(folder, force=False):
    folder.mkdir(parents=True,exist_ok=True)
    if not force and any((folder/name).exists() for name in FILES):raise ValueError('Workspace exists; choose another folder or explicitly use --force')
    for name,path in FILES.items():shutil.copy2(ASSETS/path,folder/name)
    validate(folder)
    print('Editable exports:',folder)
def install(folder,apply=False):
    validate(folder)
    if not apply:
        print('Validation only. Re-run with --apply to back up and install.')
        return
    backup=ROOT/'asset-studio/backups'/datetime.now(timezone.utc).strftime('%Y%m%d-%H%M%S-%f')
    export(backup)
    for name,path in FILES.items():
        source=folder/name
        if not source.exists():continue
        if name.endswith('.display.json'):
            # Only merge display transforms, never change the model route or texture.
            runtime=read_json(ASSETS/path);runtime['display']=read_json(source).get('display',runtime['display'])
            (ASSETS/path).write_text(json.dumps(runtime,indent=2)+'\n',encoding='utf-8')
        else:shutil.copy2(source,ASSETS/path)
    print('Installed validated assets. Backup:',backup)
def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('action',choices=('export','validate','install'))
    p.add_argument('--folder',type=Path,default=ROOT/'asset-studio/blockbench/eden_apple')
    p.add_argument('--force',action='store_true')
    p.add_argument('--apply',action='store_true')
    args=p.parse_args()
    if args.action=='export':export(args.folder,args.force)
    elif args.action=='validate':validate(args.folder)
    else:install(args.folder,args.apply)
if __name__=='__main__':
    try:main()
    except (ValueError,KeyError,TypeError,OSError,struct.error) as e:raise SystemExit('Asset studio: '+str(e))
