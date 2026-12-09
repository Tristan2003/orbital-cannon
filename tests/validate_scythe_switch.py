"""Exercise renderer switching without touching real source resources."""
from pathlib import Path
import sys, tempfile, json, shutil
sys.path.insert(0,str(Path('tools').resolve()))
import switch_scythe_renderer as s
with tempfile.TemporaryDirectory() as tmp:
    s.ROOT=Path(tmp)
    s.A=s.ROOT/'src/main/resources/assets/orbitalcannon'
    s.ITEM=s.A/'items/void_scythe.json'
    s.MARKER=s.ROOT/'run/config/orbitalcannon-gpu-scythe.enabled'
    original=Path('design-packs/legacy-arsenal/assets/orbitalcannon/items/void_scythe.json')
    target=s.ROOT/original
    target.parent.mkdir(parents=True)
    shutil.copyfile(original,target)
    s.ITEM.parent.mkdir(parents=True)
    shutil.copyfile(original,s.ITEM)
    s.ITEM.write_text(json.dumps(s.GPU_OLD))
    s.select('gpu')
    assert json.loads(s.ITEM.read_text())==s.GPU and s.MARKER.exists()
    for p in ('weapon_mesh/void_scythe.ehm','textures/weapon_mesh/scythe_0.png','weapon_mesh/desolate_scythe_source.json'):
        f=s.A/p; f.parent.mkdir(parents=True,exist_ok=True);f.write_bytes(b'test fixture')
    s.select('poly')
    assert json.loads(s.ITEM.read_text())==s.POLY and not s.MARKER.exists()
    s.select('gpu')
    assert json.loads(s.ITEM.read_text())==s.GPU
    for facing in s.FACINGS:
        s.select('gpu',facing)
        assert json.loads(s.ITEM.read_text())==s.gpu_variant(facing)
    s.select('original')
    assert json.loads(s.ITEM.read_text())==json.loads(original.read_text())
    assert (s.A/'weapon_mesh/void_scythe.ehm').read_bytes()==b'test fixture'
print('PASS main item renderer switching, marker and asset preservation')
