"""Verify original animated models are the defaults in the actual built mod."""
from pathlib import Path
import json, zipfile, hashlib
root=Path('src/main/resources/assets/orbitalcannon')
preview=Path('design-packs/quaternius-arsenal/assets/orbitalcannon')
legacy=Path('design-packs/legacy-arsenal')
names={'seraph_blade','judgement_spear','void_scythe','event_horizon_bow','aegis_shield','seraph_halo','cherub_array','orbital_remote','choir_cannon'}
def leaves(model):
    kind=model['type']
    if kind=='minecraft:model':
        yield model['model']
    elif kind=='minecraft:range_dispatch':
        yield from leaves(model['fallback'])
        for entry in model['entries']: yield from leaves(entry['model'])
    elif kind=='minecraft:condition':
        yield from leaves(model['on_true'])
        yield from leaves(model['on_false'])
    elif kind=='minecraft:composite':
        for child in model['models']: yield from leaves(child)
    else: raise AssertionError(kind)
jar=max(Path('build/libs').glob('*.jar'),key=lambda p:p.stat().st_size)
with zipfile.ZipFile(jar) as z:
    for n in names:
        item=root/'items'/f'{n}.json'
        former=legacy/'assets/orbitalcannon/items'/f'{n}.json'
        assert z.read('assets/orbitalcannon/items/'+n+'.json')==item.read_bytes()
        source=root/'weapon_mesh/desolate_scythe_source.json'
        selection=json.loads(item.read_text())['model']
        if n=='void_scythe' and selection.get('model')=={'type':'orbitalcannon:gpu_scythe'}:
            assert selection['type']=='minecraft:special' and selection['base'] in {'orbitalcannon:item/void_scythe_gpu_'+v for v in ('display','outward','forward','backward')}
            for shader in ('gpu_scythe','gpu_scythe_halo'):
                for ext in ('vsh','fsh'):
                    p='shaders/core/'+shader+'.'+ext
                    assert z.read('assets/orbitalcannon/'+p)==(root/p).read_bytes()
            p='models/'+selection['base'].split(':',1)[1]+'.json'
            assert z.read('assets/orbitalcannon/'+p)==(root/p).read_bytes()
            continue
        if n=='void_scythe' and source.exists() and selection.get('type')=='minecraft:special':
            model=json.loads(item.read_text())['model']
            assert model=={'type':'minecraft:special','base':'orbitalcannon:item/void_scythe_native_display','model':{'type':'orbitalcannon:weapon_mesh','mesh':'orbitalcannon:weapon_mesh/void_scythe.ehm'}}
            display=root/'models/item/void_scythe_native_display.json'
            assert z.read('assets/orbitalcannon/models/item/void_scythe_native_display.json')==display.read_bytes()
            assert json.loads(display.read_text())['parent']=='orbitalcannon:item/void_scythe'
            meta=json.loads(source.read_text())
            assert meta['triangles']==3940 and meta['default_model'] is True and 'CC-BY-4.0' in meta['license']
            for path,key in [('weapon_mesh/void_scythe.ehm','mesh_sha256'),('textures/weapon_mesh/scythe_0.png','runtime_texture_sha256')]:
                data=(root/path).read_bytes()
                assert hashlib.sha256(data).hexdigest()==meta[key]
                assert z.read('assets/orbitalcannon/'+path)==data
            assert z.read('assets/orbitalcannon/weapon_mesh/desolate_scythe_source.json')==source.read_bytes()
            continue
        assert item.read_bytes()==former.read_bytes(),n
        refs=list(leaves(json.loads(item.read_text())['model']))
        assert refs and all(not r.startswith('orbitalcannon:item/imported/') for r in refs)
        for ref in refs:
            p=Path('models')/(ref.split(':',1)[1]+'.json')
            assert (root/p).exists(),p
            assert z.read('assets/orbitalcannon/'+p.as_posix())==(root/p).read_bytes()
        assert json.loads((preview/'items'/f'{n}.json').read_text())['model']['model']=='orbitalcannon:item/imported/'+n
    # Verify the dedicated polygon display even when the native assets are not installed on CI.
    native='models/item/void_scythe_native_display.json'
    assert z.read('assets/orbitalcannon/'+native)==(root/native).read_bytes()
    poses=json.loads((root/native).read_text())['display']
    for hand,sign in [('righthand',1),('lefthand',-1)]:
        assert poses['firstperson_'+hand]['scale']==[.7425]*3
        assert poses['thirdperson_'+hand]['scale']==[.945]*3
        assert poses['firstperson_'+hand]['rotation']==[0,-90*sign,12*sign]
        assert poses['thirdperson_'+hand]['rotation']==[0,-90*sign,0]
    assert poses['gui']['scale']==[.42]*3
    # Keep the verified material atlas, not the old procedural texture.
    atlas=root/'textures/block/machined_relic.png'
    record=json.loads((root/'weapon_materials.json').read_text())
    assert record['atlas_sha256']==hashlib.sha256(atlas.read_bytes()).hexdigest()
    assert z.read('assets/orbitalcannon/textures/block/machined_relic.png')==atlas.read_bytes()
out=Path('build/design-packs/event-horizon-legacy-arsenal.zip')
out.parent.mkdir(parents=True,exist_ok=True)
with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED,compresslevel=9) as z:
    for p in sorted(legacy.rglob('*')):
        if p.is_file():z.write(p,p.relative_to(legacy).as_posix())
print('PASS default weapon routes and JAR contents; verified Desolate Scythe if installed; ambientCG atlas retained')
