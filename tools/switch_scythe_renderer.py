"""Select GPU or polygon scythe in the MAIN mod resources, not a resource pack.
Close Minecraft before switching. Works offline and preserves imported asset files.
"""
import argparse
import json
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
A=ROOT/'src/main/resources/assets/orbitalcannon'
ITEM=A/'items/void_scythe.json'
MARKER=ROOT/'run/config/orbitalcannon-gpu-scythe.enabled'
GPU_OLD={'model':{'type':'minecraft:special','base':'orbitalcannon:item/void_scythe','model':{'type':'orbitalcannon:gpu_scythe'}}}
GPU={'model':{'type':'minecraft:special','base':'orbitalcannon:item/void_scythe_gpu_display','model':{'type':'orbitalcannon:gpu_scythe'}}}
POLY={'model':{'type':'minecraft:special','base':'orbitalcannon:item/void_scythe_native_display','model':{'type':'orbitalcannon:weapon_mesh','mesh':'orbitalcannon:weapon_mesh/void_scythe.ehm'}}}
def gpu_variant(facing):
    import copy
    model=copy.deepcopy(GPU)
    if facing!='inward':
        model['model']['base']='orbitalcannon:item/void_scythe_gpu_'+facing
    return model
FACINGS=('inward','outward','forward','backward')
def select(mode,facing='inward'):
    old=json.loads((ROOT/'design-packs/legacy-arsenal/assets/orbitalcannon/items/void_scythe.json').read_text())
    current=json.loads(ITEM.read_text())
    if current not in (old,GPU_OLD,POLY,*(gpu_variant(f) for f in FACINGS)):
        raise SystemExit('Unrecognized custom item definition; no changes made.')
    if mode=='gpu':
        target=gpu_variant(facing)
        print('GPU scythe facing preset:',facing)
        MARKER.parent.mkdir(parents=True,exist_ok=True)
        MARKER.touch()
    elif mode=='poly':
        needed=('weapon_mesh/void_scythe.ehm','textures/weapon_mesh/scythe_0.png','weapon_mesh/desolate_scythe_source.json')
        if not all((A/p).is_file() for p in needed):
            raise SystemExit('Polygon scythe assets missing. Install the Desolate Devil Scythe first.')
        target=POLY
    else:target=old
    ITEM.write_text(json.dumps(target,indent=2)+'\n',encoding='utf-8')
    if mode!='gpu':MARKER.unlink(missing_ok=True)
    print('Default Void Scythe renderer:',mode)
    print('Main item definition:',ITEM)
    print('Rebuild and launch; disable any active resource packs overriding the Void Scythe.')
if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('mode',choices=('gpu','poly','original'))
    p.add_argument('--facing',choices=FACINGS,default='inward')
    args=p.parse_args()
    select(args.mode,args.facing)
