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
        assert item.read_bytes()==former.read_bytes(),n
        assert z.read('assets/orbitalcannon/items/'+n+'.json')==item.read_bytes()
        refs=list(leaves(json.loads(item.read_text())['model']))
        assert refs and all(not r.startswith('orbitalcannon:item/imported/') for r in refs)
        for ref in refs:
            p=Path('models')/(ref.split(':',1)[1]+'.json')
            assert (root/p).exists(),p
            assert z.read('assets/orbitalcannon/'+p.as_posix())==(root/p).read_bytes()
        assert json.loads((preview/'items'/f'{n}.json').read_text())['model']['model']=='orbitalcannon:item/imported/'+n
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
print('PASS all nine original weapon model definitions in the actual JAR; ambientCG atlas retained; sourced pack optional')
