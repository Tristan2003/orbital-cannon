"""Validate the sourced model preview and create a standard resource pack ZIP."""
from pathlib import Path
import json, math, re, zipfile

root=Path('design-packs/quaternius-arsenal')
a=root/'assets/orbitalcannon'
rows=json.loads((root/'MODEL-SOURCES.json').read_text())
names={'seraph_blade','judgement_spear','void_scythe','event_horizon_bow','aegis_shield','seraph_halo','cherub_array','orbital_remote','choir_cannon'}
assert len(rows)==9 and {r['weapon'] for r in rows}==names
meta=json.loads((root/'pack.mcmeta').read_text())['pack']
assert meta['min_format']==meta['max_format']==[97,1]
for row in rows:
    name=row['weapon']
    assert row['author']=='Quaternius' and row['license']=='CC0-1.0'
    assert re.fullmatch(r'[0-9a-f]{40}',row['source_git_blob'])
    assert '/blob/e47a86cdc6a7c57ea8c8e515602953da2e24c50e/' in row['source']
    assert row['source'].endswith('.glb') and row['triangles']>0
    model=json.loads((a/'models/item/imported'/f'{name}.json').read_text())
    item=json.loads((a/'items'/f'{name}.json').read_text())['model']
    assert item['model']=='orbitalcannon:item/imported/'+name
    assert 1<=len(model['elements'])==row['cuboids']<=700
    assert model['textures']['machined']=='orbitalcannon:block/machined_relic'
    assert {'firstperson_righthand','firstperson_lefthand','thirdperson_righthand','thirdperson_lefthand','gui','ground','fixed'}<=model['display'].keys()
    for element in model['elements']:
        assert len(element['from'])==len(element['to'])==3
        assert all(math.isfinite(x) and math.isfinite(y) and -16<=x<y<=32 for x,y in zip(element['from'],element['to']))
        assert set(element['faces'])=={'north','south','east','west','up','down'}
        assert all(f['texture']=='#machined' and len(f['uv'])==4 and all(0<=v<=16 for v in f['uv']) for f in element['faces'].values())
        assert 0<=element.get('light_emission',0)<=15
out=Path('build/design-packs/event-horizon-quaternius-arsenal.zip')
out.parent.mkdir(parents=True,exist_ok=True)
with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED,compresslevel=9) as z:
    for p in sorted(root.rglob('*')):
        if p.is_file(): z.write(p,p.relative_to(root).as_posix())
with zipfile.ZipFile(out) as z:
    assert z.testzip() is None and 'pack.mcmeta' in z.namelist()
print(f'PASS nine licensed source-derived models; {sum(r["cuboids"] for r in rows)} cuboids; {out}')
