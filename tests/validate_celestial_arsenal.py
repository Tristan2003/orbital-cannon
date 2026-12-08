from pathlib import Path
import json
a=Path('src/main/resources/assets/orbitalcannon')
d=Path('src/main/resources/data/orbitalcannon')
m=Path('src/main/java/com/example/orbitalcannon')
for name in ('judgement_spear','seraph_halo','choir_cannon','cherub_array'):
    recipe=json.loads((d/'recipe'/f'{name}.json').read_text())
    assert recipe['result']['id']=='orbitalcannon:'+name
    assert set(''.join(recipe['pattern']).replace(' ',''))==set(recipe['key'])
    item=json.loads((Path('design-packs/legacy-arsenal/assets/orbitalcannon/items')/f'{name}.json').read_text())
    outer=item['model']
    assert outer['type']=='minecraft:range_dispatch' and outer['index']==125
    item['model']=outer['fallback']
    assert item['model']['type']=='minecraft:composite'
    assert item['hand_animation_on_swap'] is False
    chassis,dispatch=item['model']['models']
    assert chassis['model']=='orbitalcannon:item/'+name+'_chassis'
    assert dispatch['index']==126 and dispatch['property']=='minecraft:custom_model_data'
    assert [f['threshold'] for f in dispatch['entries']]==list(range(24))
    model=json.loads((a/'models/item'/f'{name}.json').read_text())
    assert 30<=len(model['elements'])<=85
    assert all(t.startswith('orbitalcannon:block/') for t in model['textures'].values())
s=(m/'CelestialArsenal.java').read_text()
assert 'JUDGEMENT(64,24,CelestialBalance.JUDGEMENT_RADIUS)' in s and 'HALO(48,120,9)' in s
assert 'MAX_CASTS=8' in s and 'instanceof Mob mob' in s and 'instanceof Enemy' not in s
assert 'projectile.getOwner() instanceof Mob owner&&eligibleMob(owner)' in s and 'RiftArmor.fullSet(mob)' in s
assert 'setBlock(' not in s and 'OrbitalStrike.start(' not in s and 'sendSystemMessage' not in s
assert 'CelestialArsenal.clear()' in (m/'OrbitalCannonMod.java').read_text()
print('PASS celestial recipes, 3D models, timings, target filters and non-excavation (source checks)')

assert all(x not in s for x in ('sendParticles(', 'ParticleTypes', 'ParticleOptions', 'orbitalBeam(', 'curvedRay(', 'mote('))
assert 'visualSnapshot(c)' in s and 'visualBolt(c,' in s
assert 'c.deflectionFx++<2' in s and '128.*128.' in s
print('PASS particle-free relics, bounded deflection effects and local observers')
assert 'cooldown' not in s.split('enum Kind {',1)[1].split('static Item',1)[0]
assert 'ACTIVE.stream().anyMatch' not in s
for name in ('CelestialRelicItem.java','OrbitalRemoteItem.java'):
    assert 'addCooldown(' not in (m/name).read_text()
assert 'if(ACTIVE.size()>=MAX_CASTS)' in s
print('PASS zero item cooldowns, overlapping relic casts and bounded workload')

assert 'c.struck.add(e.getUUID())' in s and 'c.owner.hasLineOfSight(e)' in s
assert 'return tickCherub(c)' in s and 'return tickChoir(c)' in s

# Entity-anchored visuals must never reintroduce stale snapshot interpolation.
client=Path('src/client/java/com/example/orbitalcannon/client')
gpu=(client/'CelestialGpu.java').read_text()
assert 'entity.getPosition(partial)' in gpu and 's.world().getEntity(s.anchorId())' in gpu
assert 's.previous().lerp' not in gpu
assert 'c.age<c.kind.duration' in s and 'c.owner.getId()' in s
assert 'celestial_visual_v2' in (m/'network/CelestialVisualPayload.java').read_text()
assert (client/'CelestialDepthSnapshot.java').read_text().count('copyTextureToTexture(')==1
assert (client/'CelestialRefraction.java').read_text().count('copyTextureToTexture(')==1
assert 'copyTextureToTexture(' not in (client/'CelestialVolumeRenderer.java').read_text()
print('PASS entity anchoring, impact detachment and shared depth copy source checks')

assert 'judgementBlast(c)' in s and 'CelestialBalance.blastDamage(distance)' in s
assert 'CelestialBalance.CHOIR_PUSH' in s and 'CelestialBalance.CHOIR_DAMAGE' in s
assert 'CelestialBalance.HALO_PULSE_INTERVAL' in s and 'CelestialBalance.HALO_DAMAGE' in s
assert 'CelestialBalance.CHERUB_BOLT_DAMAGE' in s and 'CelestialBalance.CHERUB_FINAL_DAMAGE' in s
assert 'CelestialBalance.blastRadius(d)' in (client/'CelestialMesh.java').read_text()
assert 'CelestialBalance.blastRadius(d)' in (client/'CelestialVolumes.java').read_text()
print('PASS combat balance, radial blast and synchronized GPU impact radius')

assert 'armourVisual(' not in s and 'CelestialArsenal.shield(' not in (m/'OrbitalStrike.java').read_text()
assert 'Map<Integer,Cast> armour' not in gpu and 'p.kind()>3' in gpu
assert 'case 4 ->' not in (client/'CelestialMesh.java').read_text()
print('PASS armour world FX retired; weapon anchoring preserved')

# Check static mesh bounds, valid rotation angles and texture coordinates.
import struct,zlib
atlas=(a/'textures/block/machined_relic.png').read_bytes()
assert atlas[:8]==b'\x89PNG\r\n\x1a\n'
size=struct.unpack('>II',atlas[16:24])
manifest=a/'weapon_materials.json'
assert size==((256,256) if manifest.exists() else (128,128))
if manifest.exists():
    import hashlib
    provenance=json.loads(manifest.read_text())
    assert provenance['atlas_sha256']==hashlib.sha256(atlas).hexdigest()
    assert [m['asset'] for m in provenance['materials']]==['Metal037','Metal012','Leather007']
    assert all(m['license']=='CC0-1.0' and len(m['color_sha256'])==64 for m in provenance['materials'])
pos=8; compressed=b''
while pos<len(atlas):
    n=struct.unpack('>I',atlas[pos:pos+4])[0]; kind=atlas[pos+4:pos+8]; data=atlas[pos+8:pos+8+n]
    assert zlib.crc32(kind+data)==struct.unpack('>I',atlas[pos+8+n:pos+12+n])[0]
    if kind==b'IDAT': compressed+=data
    pos+=12+n
assert len(zlib.decompress(compressed))==size[1]*(size[0]*4+1)
for name in ('judgement_spear','seraph_halo','choir_cannon','cherub_array'):
    model=json.loads((a/'models/item'/f'{name}.json').read_text())
    assert model['textures']['machined']=='orbitalcannon:block/machined_relic'
    for element in model['elements']:
        assert all(-16<=x<y<=32 for x,y in zip(element['from'],element['to']))
        assert len(element['faces'])==6
        if 'rotation' in element: assert element['rotation']['angle'] in (-45,-22.5,0,22.5,45)
        for face in element['faces'].values():
            assert face['texture']=='#machined' and all(0<=v<=16 for v in face['uv'])
print('PASS machined relic model bounds, texture atlas and valid rotations')

# Only moving parts are frame-dispatched; static body and displays are inherited.
for name in ('judgement_spear','seraph_halo','choir_cannon','cherub_array'):
    base=json.loads((a/'models/item'/f'{name}.json').read_text())
    chassis=json.loads((a/'models/item'/f'{name}_chassis.json').read_text())
    assert chassis['parent']=='orbitalcannon:item/'+name
    frames=[]
    for i in range(16):
        f=json.loads((a/'models/item'/f'{name}_living_{i:02d}.json').read_text())
        assert f['parent']=='orbitalcannon:item/'+name
        assert len(chassis['elements'])+len(f['elements'])==len(base['elements'])
        for el in f['elements']:
            assert all(-16<=v<w<=32 for v,w in zip(el['from'],el['to']))
            if 'rotation' in el:assert el['rotation']['angle'] in (-45,-22.5,22.5,45)
            if 'light_emission' in el:assert 0<=el['light_emission']<=15
        frames.append(json.dumps(f,sort_keys=True))
    assert len(set(frames))==16
mix=(client.parent/'mixin/RiftKeyModelMixin.java').read_text()
assert 'index!=126' in mix and 'index==127' in mix
assert 'time*16L/period' in mix and 'time*24L/' in mix
sounds=json.loads((a/'sounds.json').read_text())
for name in ('spear','halo','choir','cherub'):
    assert sounds['relic_'+name]['sounds'][0]['attenuation_distance']==16
print('PASS four living relic animations, static fallback, bounded local activation sounds')

for name in ('judgement_spear','seraph_halo','choir_cannon','cherub_array'):
    active=[]
    for i in range(8):
        f=json.loads((a/'models/item'/f'{name}_active_{i:02d}.json').read_text())
        idle=json.loads((a/'models/item'/f'{name}_living_00.json').read_text())
        assert f['parent']==idle['parent'] and len(f['elements'])==len(idle['elements'])
        for el in f['elements']:
            assert all(-16<=v<w<=32 for v,w in zip(el['from'],el['to']))
        active.append(json.dumps(f,sort_keys=True))
    assert len(set(active))==8
assert 'RelicPresentation.frame(stack,level,kind)' in mix
assert 'feedback(c.owner,c.kind,c.visualId,c.age' in s
assert 'ServerPlayNetworking.send(player,new RelicStatePayload' in s
assert 'RelicTooltips.register()' in (client/'OrbitalCannonClient.java').read_text()
print('PASS active baked poses, owner-only feedback and tooltip registration')

# All four secondary relics use the same mob eligibility predicate.
assert 'return e instanceof Mob mob&&mob.isAlive()&&!RiftArmor.fullSet(mob);' in s
assert 'hostile(' not in s and 'nearestHostile(' not in s
assert s.count('eligibleMob(')>=7 and s.count('nearestMob(')==3
assert 'if(amount<=0||!eligibleMob(target))return;' in s
assert 'all mobs, including pets' in json.loads((a/'lang/en_us.json').read_text())['tooltip.orbitalcannon.relic.reusable']
print('PASS all-mob targeting, player exclusion and retained full Rift set protection (source checks)')

# Hand pose dispatch wraps rather than replaces the normal animated model.
for name in ('judgement_spear','seraph_halo','choir_cannon','cherub_array','orbital_remote'):
    outer=json.loads((Path('design-packs/legacy-arsenal/assets/orbitalcannon/items')/f'{name}.json').read_text())['model']
    assert outer['index']==125 and outer['fallback']['type']=='minecraft:composite'
    expected=12 if name in ('judgement_spear','choir_cannon') else 8
    assert [e['threshold'] for e in outer['entries']]==list(range(1,expected+1))
    poses=[]
    for entry in outer['entries']:
        p=a/'models'/(entry['model']['model'].split(':')[1]+'.json')
        j=json.loads(p.read_text())
        assert j['parent']=='orbitalcannon:item/'+name
        for side in ('firstperson_righthand','firstperson_lefthand'):
            assert len(j['display'][side]['rotation'])==3 and len(j['display'][side]['translation'])==3
        poses.append(json.dumps(j,sort_keys=True))
    assert len(set(poses))==expected
assert 'index==125' in mix
assert 'RelicPreferences.toggleHud()' in (client/'OrbitalCannonClient.java').read_text()
print('PASS hand pose dispatch and persistent HUD toggle')
