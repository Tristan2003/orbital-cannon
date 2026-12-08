from pathlib import Path
import json,struct,zlib
root=Path('src/main/resources')
a=root/'assets/orbitalcannon'
def load(p):return json.loads(p.read_text())
item=load(Path('design-packs/legacy-arsenal/assets/orbitalcannon/items/orbital_remote.json'))['model']
assert item['index']==125
item=item['fallback']
assert item['type']=='minecraft:composite'
dispatch=item['models'][1]
assert dispatch['property']=='minecraft:custom_model_data' and dispatch['index']==127
assert [e['threshold'] for e in dispatch['entries']]==list(range(24))
rotors=[]
for e in dispatch['entries']:
    model=load(a/'models'/ (e['model']['model'].split(':')[1]+'.json'))
    assert model['parent']=='orbitalcannon:item/rift_key_chassis'
    assert len(model['elements'])==11
    rotors.append(model)
assert len({json.dumps(r,sort_keys=True) for r in rotors})==24
chassis=load(a/'models/item/rift_key_chassis.json')
assert len(chassis['elements'])>=48
assert 'firstperson_righthand' in chassis['display'] and 'gui' in chassis['display']
for model in [chassis]+rotors:
    for e in model['elements']:
        assert all(x<y for x,y in zip(e['from'],e['to']))
        assert set(e['faces'])=={'up','down','north','south','east','west'}
png=(a/'textures/block/rift_key_energy.png').read_bytes()
assert png[:8]==b'\x89PNG\r\n\x1a\n'
assert struct.unpack('>II',png[16:24])==(16,192)
pos=8;compressed=b''
while pos<len(png):
    n=struct.unpack('>I',png[pos:pos+4])[0]
    kind=png[pos+4:pos+8];payload=png[pos+8:pos+8+n]
    assert zlib.crc32(kind+payload)==struct.unpack('>I',png[pos+8+n:pos+12+n])[0]
    if kind==b'IDAT':compressed+=payload
    pos+=12+n
assert len(zlib.decompress(compressed))==192*(16*4+1)
recipe=load(root/'data/orbitalcannon/recipe/rift_key.json')
assert recipe['result']=={'id':'orbitalcannon:orbital_remote','count':1}
assert set(''.join(recipe['pattern']).replace(' ',''))==set(recipe['key'])
adv=load(root/'data/orbitalcannon/advancement/recipes/tools/rift_key.json')
assert set(adv['criteria'])=={'has_nether_star'}
assert adv['requirements']==[['has_nether_star']]
assert adv['rewards']['recipes']==['orbitalcannon:rift_key']
assert all(tex.split(':')[1].startswith('block/') for tex in chassis['textures'].values()), 'mixed atlas references'
assert (a/'textures/block/rift_controller_palette.png').read_bytes()[:8]==b'\x89PNG\r\n\x1a\n'
assert (a/'textures/block/rift_key_energy.png.mcmeta').exists()
assert not (a/'textures/item/rift_key_energy.png').exists()
m=Path('src/main/java/com/example/orbitalcannon')
for p in ['OrbitalRemoteItem.java','OrbitalStrike.java']:
    text=(m/p).read_text()
    assert 'ECHO' not in text and 'boolean breach' not in text
assert 'OrbitalStrike.start(server,lock.pos(),sp)' in (m/'OrbitalRemoteItem.java').read_text()
print('PASS 24 unique 3D poses, animated texture, recipe and destructive-only targeting')
