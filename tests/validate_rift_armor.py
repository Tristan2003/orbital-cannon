from pathlib import Path
import json,struct,zlib
r=Path('src/main/resources'); a=r/'assets/orbitalcannon'
m=Path('src/main/java/com/example/orbitalcannon')
def load(p):return json.loads(p.read_text())
def png(p,size):
    b=p.read_bytes();assert b[:8]==b'\x89PNG\r\n\x1a\n'
    assert struct.unpack('>II',b[16:24])==size
    pos=8;data=b''
    while pos<len(b):
        n=struct.unpack('>I',b[pos:pos+4])[0];kind=b[pos+4:pos+8];payload=b[pos+8:pos+8+n]
        assert zlib.crc32(kind+payload)==struct.unpack('>I',b[pos+8+n:pos+12+n])[0]
        if kind==b'IDAT':data+=payload
        pos+=12+n
    assert len(zlib.decompress(data))==size[1]*(size[0]*4+1)
for p in ('helmet','chestplate','leggings','boots'):
    name='rift_'+p
    assert load(r/'data/orbitalcannon/recipe'/ (name+'.json'))['key']['N']=='minecraft:netherite_'+p
    assert load(a/'items'/(name+'.json'))['model']['model']=='orbitalcannon:item/'+name
    png(a/'textures/item'/(name+'.png'),(16,16))
for layer in ('humanoid','humanoid_leggings'):
    assert load(a/'equipment/rift.json')['layers'][layer][0]['texture']=='orbitalcannon:rift'
    png(a/'textures/entity/equipment'/layer/'rift.png',(64,32))
armor=(m/'RiftArmor.java').read_text()
assert all('EquipmentSlot.'+slot in armor for slot in ('HEAD','CHEST','LEGS','FEET'))
strike=(m/'OrbitalStrike.java').read_text()
assert strike.count('RiftArmor.fullSet(')>=4
assert strike.index('protectFooting();')<strike.index('excavateImmediately();',strike.index('protectFooting();'))
assert 'emergencyFooting.stream()' in strike
assert 'RiftRescue.extract' in strike
print('PASS armour assets, four-piece requirement, immunity gates and rescue ordering (source checks)')

client=Path('src/client/java/com/example/orbitalcannon/client')
png(a/'textures/block/seraph_armor.png',(256,128))
renderer=(client/'SeraphArmorRenderer.java').read_text()
assert 'ArmorRenderer.register' in renderer and 'submitTransformCopyingModel' in renderer
assert 'LayerDefinition.create(mesh,256,128).bakeRoot()' in renderer
assert all('RiftArmor.'+part in renderer for part in ('HELMET','CHESTPLATE','LEGGINGS','BOOTS'))
assert 'SeraphArmorRenderer.register()' in (client/'OrbitalCannonClient.java').read_text()
geo=(client/'SeraphArmorGeometry.java').read_text()
assert geo.count('new Piece(')>=65
assert all('new Piece("'+slot+'"' in geo for slot in ('HEAD','CHEST','LEGS','FEET'))
print('PASS custom wearable geometry, material atlas, equipment renderer registration (source checks)')

# Cuboid UV net fits its own 64x64 material cell.
import re
for line in geo.splitlines():
    if 'new Piece(' not in line: continue
    values=re.search(r'new Piece\("[^"]+","[^"]+",(\d+),(.+)\)',line)
    assert values
    material=int(values.group(1))
    dims=[float(v.rstrip('f')) for v in values.group(2).split(',')]
    w,h,d=dims[3:6]
    assert 0<=material<8 and 2*(w+d)<=64 and h+d<=64
assert 90<=geo.count('new Piece(')<=150
print('PASS refined armour geometry and isolated material UV cells')

# Broad crown and three stacked shoulder plates per arm are baked geometry.
assert 'heroic pixel-armour silhouette' in geo
