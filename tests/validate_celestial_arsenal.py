from pathlib import Path
import json
a=Path('src/main/resources/assets/orbitalcannon')
d=Path('src/main/resources/data/orbitalcannon')
m=Path('src/main/java/com/example/orbitalcannon')
for name in ('judgement_spear','seraph_halo','choir_cannon','cherub_array'):
    recipe=json.loads((d/'recipe'/f'{name}.json').read_text())
    assert recipe['result']['id']=='orbitalcannon:'+name
    assert set(''.join(recipe['pattern']).replace(' ',''))==set(recipe['key'])
    item=json.loads((a/'items'/f'{name}.json').read_text())
    assert item['model']['model']=='orbitalcannon:item/'+name
    model=json.loads((a/'models/item'/f'{name}.json').read_text())
    assert len(model['elements'])>=12
    assert all(t.startswith('orbitalcannon:block/') for t in model['textures'].values())
s=(m/'CelestialArsenal.java').read_text()
assert 'JUDGEMENT(64,24,CelestialBalance.JUDGEMENT_RADIUS)' in s and 'HALO(48,120,9)' in s
assert 'MAX_CASTS=8' in s and 'instanceof Enemy' in s
assert 'projectile.getOwner()' in s and 'RiftArmor.fullSet(living)' in s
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
