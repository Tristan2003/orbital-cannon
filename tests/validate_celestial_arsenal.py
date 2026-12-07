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
assert 'JUDGEMENT(64,24,3)' in s and 'HALO(48,120,9)' in s
assert 'MAX_CASTS=8' in s and 'instanceof Enemy' in s
assert 'projectile.getOwner()' in s and 'RiftArmor.fullSet(living)' in s
assert 'setBlock(' not in s and 'OrbitalStrike.start(' not in s and 'sendSystemMessage' not in s
assert 'CelestialArsenal.clear()' in (m/'OrbitalCannonMod.java').read_text()
print('PASS celestial recipes, 3D models, timings, target filters and non-excavation (source checks)')

assert 'sendParticles(p,particle,true,true,' in s
assert all(x in s for x in ('orbitalBeam(c.level,c.center)', 'tiltedRing(', 'shockwave(', 'singularity(', 'curvedRay(', 'ParticleTypes.SOUL_FIRE_FLAME', 'ParticleTypes.REVERSE_PORTAL', 'ParticleTypes.SQUID_INK'))
assert 'c.deflectionFx++<2' in s and '128.*128.' in s
assert 'ParticleTypes.WAX_ON' not in s
print('PASS singularity visual helpers, bounded deflection effects and local observers (source checks)')

assert 'cooldown' not in s.split('enum Kind {',1)[1].split('static Item',1)[0]
assert 'ACTIVE.stream().anyMatch' not in s
for name in ('CelestialRelicItem.java','OrbitalRemoteItem.java'):
    assert 'addCooldown(' not in (m/name).read_text()
assert 'if(ACTIVE.size()>=MAX_CASTS)' in s
print('PASS zero item cooldowns, overlapping relic casts and bounded workload')

assert 'c.struck.add(e.getUUID())' in s and 'c.owner.hasLineOfSight(e)' in s
assert 'return tickCherub(c)' in s and 'return tickChoir(c)' in s
