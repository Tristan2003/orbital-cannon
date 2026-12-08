from pathlib import Path
import json,zipfile,struct,zlib
m=Path('src/main/java/com/example/orbitalcannon')
c=Path('src/client/java/com/example/orbitalcannon/client')
a=Path('src/main/resources/assets/orbitalcannon')
d=Path('src/main/resources/data/orbitalcannon/recipe')
mod=(m/'OrbitalCannonMod.java').read_text()
eden=(m/'EdenAppleItem.java').read_text()
assert 'EDEN_APPLE=EdenAppleItem.register()' in mod and 'entries.accept(EDEN_APPLE)' in mod
assert 'CelestialArsenal.register();' not in mod
assert 'BLADE=piece(' not in (m/'DivineArsenal.java').read_text()
assert 'entries.accept(ORBITAL_REMOTE)' in mod and 'RiftArmor.register()' in mod
old=('seraph_blade','judgement_spear','void_scythe','event_horizon_bow','aegis_shield','seraph_halo','cherub_array','choir_cannon')
for name in old:
    assert not (d/(name+'.json')).exists()
    assert (Path('design-packs/retired-recipes')/(name+'.json')).exists()
assert json.loads((d/'eden_apple.json').read_text())['result']['id']=='orbitalcannon:eden_apple'
for route in ('DivineArsenal.Kind.BLADE','CelestialArsenal.Kind.JUDGEMENT','DivineArsenal.Kind.SCYTHE','DivineArsenal.fireBow','CelestialArsenal.Kind.HALO','CelestialArsenal.Kind.CHERUB','CelestialArsenal.Kind.CHOIR'):
    assert route in eden
assert 'EdenMode.AEGIS' in (m/'DivineArsenal.java').read_text() and 'EdenMode.AEGIS' in (c/'CelestialGpu.java').read_text()
assert 'persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT)' in eden
assert '!EdenMode.valid(id)' in eden and '!isApple(stack)' in eden
assert 'addCooldown(' not in eden
assert 'EdenAppleItem.setRenderProvider(new GeoRenderProvider()' in (c/'EdenAppleRenderer.java').read_text()
assert 'public Object getRenderProvider()' in eden and 'import com.geckolib.animatable.client.' not in eden
assert 'net.minecraft.client.' not in eden and 'createGeoRenderer(' not in eden
assert 'EdenMode.values()' in (c/'EdenWheel.java').read_text()
model='geckolib/models/item/eden_apple.geo.json'
animation='geckolib/animations/item/eden_apple.animation.json'
texture='textures/item/eden_apple.png'
item='items/eden_apple.json'
geo=json.loads((a/model).read_text())['minecraft:geometry'][0]
bones=geo['bones'];names={b['name'] for b in bones}
assert len(names)==len(bones) and all(b.get('parent') in names for b in bones if 'parent' in b)
assert sum(len(b.get('cubes',[])) for b in bones)<240
animations=json.loads((a/animation).read_text())['animations']
assert set(animations)=={'eden.idle','eden.switch','eden.attack','eden.charge'}
assert all(set(anim['bones'])<=names for anim in animations.values())
assert json.loads((a/item).read_text())['model']['model']['type']=='geckolib:geckolib'
data=(a/texture).read_bytes()
assert data[:8]==b'\x89PNG\r\n\x1a\n'
w,h=struct.unpack('>II',data[16:24])
assert (w,h)==(geo['description']['texture_width'],geo['description']['texture_height']) and 1<=w<=2048 and 1<=h<=2048
i=8;compressed=b''
while i<len(data):
    n=struct.unpack('>I',data[i:i+4])[0];kind=data[i+4:i+8];part=data[i+8:i+8+n]
    assert zlib.crc32(kind+part)==struct.unpack('>I',data[i+8+n:i+12+n])[0]
    if kind==b'IDAT':compressed+=part
    i+=12+n
assert zlib.decompress(compressed)  # PNG may be indexed, RGB or RGBA after Blockbench export
jars=[p for p in Path('build/libs').glob('*.jar') if not p.name.endswith('-sources.jar')]
with zipfile.ZipFile(max(jars,key=lambda p:p.stat().st_size)) as jar:
    for path in (model,animation,texture,item,'models/item/eden_apple.json'):
        assert jar.read('assets/orbitalcannon/'+path)==(a/path).read_bytes()
    for name in old:assert 'data/orbitalcannon/recipe/'+name+'.json' not in jar.namelist()
    assert 'data/orbitalcannon/recipe/eden_apple.json' in jar.namelist()
    assert 'geckolib' in json.loads(jar.read('fabric.mod.json'))['depends']
print('PASS unified Eden item, retired recipes, eight original ability routes, synchronized modes, GeckoLib assets and packaged JAR')

gpu=(c/'CelestialGpu.java').read_text()
assert 'if(edenLens!=null)fields.add(edenLens)' in gpu and 'edenLens=heldEdenLens()' in gpu
assert 'RelicPreferences.edenLensing()' in gpu and 'getCameraType().isFirstPerson()' in gpu
assert 'if(edenLens==null&&frames.isEmpty()' in gpu
assert 'DataTickets.PACKED_LIGHT' in (c/'EdenAppleRenderer.java').read_text()
assert 'EdenWheelLayout.spans' in (c/'EdenWheel.java').read_text()
print('PASS held lens integration, emissive mode tint and cached wheel geometry')

renderer=(c/'EdenAppleRenderer.java').read_text()
assert 'EdenPlasmaRenderer.emit(pose.last(),out,tint,phase)' in renderer
assert 'EdenAnimatedLens.capture(context,root.getTranslateY()/16f,root.getScaleY())' in renderer
assert 'EdenAnimatedLens.current(mc,mode.ordinal())' in gpu
assert 'p.radius()*scale' in gpu
assert 'RelicPreferences.edenPlasma()' in renderer
print('PASS plasma root attachment and bounded prior-frame lens samples')
