"""Install the verified Desolate Devil Scythe as the default mod item.
Run from any directory; pass the original, unmodified resource-pack ZIP.
Standard-library only, offline, no need for a resource pack after rebuilding.
"""
import argparse
import hashlib
import json
import struct
from pathlib import Path
import zipfile
from fix_scythe_orientation import apply as fix_orientation

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/orbitalcannon'
PREFIX='assets/orbitalcannon/'
FILES={
    PREFIX+'items/void_scythe.json':'0dac72bf4ae0bbe1b68d36b87cf8f313c92b4644843c5e66d0532a8348c82475',
    PREFIX+'weapon_mesh/void_scythe.ehm':'3565088ae82f03ae96ccb1291b024fd7a14523392761629e12cd61a82bb5f75d',
    PREFIX+'textures/weapon_mesh/scythe_0.png':'0aaa4ab43befa42bc167c3fd5ae214413ea00aa09e4ee1fb53f697bf6eefb701',
    'MODEL-SOURCE.json':'120127a07f516db7815f32a41e3014d83707bc40ea7016f2e9f0236ac02c72af',
}
def digest(data): return hashlib.sha256(data).hexdigest()
def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('pack',type=Path)
    args=p.parse_args()
    if not (ROOT/'gradlew.bat').exists() or not (ROOT/'src/client/java/com/example/orbitalcannon/client/WeaponMeshRenderer.java').exists():
        raise SystemExit('Event Horizon native mesh renderer is required.')
    with zipfile.ZipFile(args.pack) as z:
        verified={}
        for name,expected in FILES.items():
            info=z.getinfo(name)
            if info.file_size>8*1024*1024:raise ValueError('Unexpected size: '+name)
            data=z.read(info)
            if digest(data)!=expected:raise ValueError('Asset hash mismatch: '+name)
            verified[name]=data
    manifest=json.loads(verified['MODEL-SOURCE.json'])
    assert manifest['triangles']==3940 and manifest['mesh_sha256']==FILES[PREFIX+'weapon_mesh/void_scythe.ehm']
    manifest['runtime_texture_sha256']=FILES[PREFIX+'textures/weapon_mesh/scythe_0.png']
    manifest['default_model']=True
    # All data is validated before writing; activate the new item definition last.
    item=ASSETS/'items/void_scythe.json'
    original=ROOT/'design-packs/legacy-arsenal/assets/orbitalcannon/items/void_scythe.json'
    current=json.loads(item.read_text())
    installed=json.loads(verified[PREFIX+'items/void_scythe.json'])
    corrected=json.loads(verified[PREFIX+'items/void_scythe.json'])
    corrected['model']['base']='orbitalcannon:item/void_scythe_native_display'
    if current not in (json.loads(original.read_text()),installed,corrected):
        raise ValueError('Unexpected local item changes; refusing to overwrite custom work.')
    for name,data in verified.items():
        if name=='MODEL-SOURCE.json' or name.endswith('/items/void_scythe.json'):continue
        target=ASSETS/name.removeprefix(PREFIX)
        target.parent.mkdir(parents=True,exist_ok=True)
        target.write_bytes(data)
    provenance=ASSETS/'weapon_mesh/desolate_scythe_source.json'
    provenance.write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
    item.write_bytes(verified[PREFIX+'items/void_scythe.json'])
    fix_orientation()
    print('Installed 3,940-triangle Desolate Devil Scythe and 2K texture in main mod resources.')
    print('Rebuild with gradlew.bat clean build. Disable other arsenal resource packs.')
    print('Attribution: nodgerty / CC BY 4.0; see weapon_mesh/desolate_scythe_source.json')
if __name__=='__main__':main()
