"""Select a dedicated display transform for the locally installed native scythe."""
import argparse, json
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
A=ROOT/'src/main/resources/assets/orbitalcannon'
OLD='orbitalcannon:item/void_scythe'
NEW='orbitalcannon:item/void_scythe_native_display'
def apply():
    p=A/'items/void_scythe.json'
    item=json.loads(p.read_text())
    m=item['model']
    if m.get('type')!='minecraft:special' or m.get('model',{}).get('type')!='orbitalcannon:weapon_mesh':
        raise SystemExit('Native scythe is not installed. Run tools/install_desolate_scythe.py first.')
    if m.get('base') not in (OLD,NEW):
        raise SystemExit('Unexpected custom scythe base; refusing to overwrite.')
    m['base']=NEW
    p.write_text(json.dumps(item,indent=2)+'\n',encoding='utf-8')
    print('Native scythe orientation fixed (180-degree yaw correction). Mesh and texture unchanged.')
if __name__=='__main__':apply()
