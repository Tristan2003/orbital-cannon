"""Ensure every actual mod item resolves to a sourced model, not the legacy geometry."""
from pathlib import Path
import json, zipfile
root=Path('src/main/resources/assets/orbitalcannon')
preview=Path('design-packs/quaternius-arsenal/assets/orbitalcannon')
legacy=Path('design-packs/legacy-arsenal')
manifest=json.loads((root/'MODEL-SOURCES.json').read_text())
names={r['weapon'] for r in manifest}
assert len(names)==9
def leaves(model):
    if model['type']=='minecraft:model':
        yield model['model']
    elif model['type']=='minecraft:range_dispatch':
        yield from leaves(model['fallback'])
        for entry in model['entries']: yield from leaves(entry['model'])
    elif model['type']=='minecraft:condition':
        yield from leaves(model['on_true'])
        yield from leaves(model['on_false'])
    else: raise AssertionError(model)
jar=max(Path('build/libs').glob('*.jar'),key=lambda p:p.stat().st_size)
with zipfile.ZipFile(jar) as z:
    for row in manifest:
        n=row['weapon']
        item=root/'items'/f'{n}.json'
        current=json.loads(item.read_text())
        former=legacy/'assets/orbitalcannon/items'/f'{n}.json'
        assert current!=json.loads(former.read_text()),n
        assert z.read('assets/orbitalcannon/items/'+n+'.json')==item.read_bytes()
        refs=list(leaves(current['model']))
        assert 'orbitalcannon:item/imported/'+n in refs
        for ref in refs:
            assert ref.startswith('orbitalcannon:item/imported/'),ref
            p=Path('models')/(ref.split(':',1)[1]+'.json')
            assert (root/p).exists(),p
            assert z.read('assets/orbitalcannon/'+p.as_posix())==(root/p).read_bytes()
            m=json.loads((root/p).read_text())
            if 'parent' in m:
                assert m['parent']=='orbitalcannon:item/imported/'+n
            else:
                for e in m['elements']:
                    assert all(-16<=x<y<=32 for x,y in zip(e['from'],e['to']))
        mesh=root/'models/item/imported'/f'{n}.json'
        assert mesh.read_bytes()==(preview/'models/item/imported'/f'{n}.json').read_bytes()
        assert len(json.loads(mesh.read_text())['elements'])==row['cuboids']
        if n=='event_horizon_bow':
            assert len(refs)==4 and current['model']['property']=='minecraft:using_item'
        if n in ('judgement_spear','seraph_halo','cherub_array','choir_cannon','orbital_remote'):
            assert current['model']['index']==125 and len(refs) in (9,13)
    assert z.read('assets/orbitalcannon/MODEL-SOURCES.json')==(root/'MODEL-SOURCES.json').read_bytes()
out=Path('build/design-packs/event-horizon-legacy-arsenal.zip')
out.parent.mkdir(parents=True,exist_ok=True)
with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED,compresslevel=9) as z:
    for p in sorted(legacy.rglob('*')):
        if p.is_file():z.write(p,p.relative_to(legacy).as_posix())
print('PASS all nine sourced model routes in actual JAR; bow draw and five inspection routes; legacy pack packaged')
