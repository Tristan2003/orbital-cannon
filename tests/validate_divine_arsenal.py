from pathlib import Path
import json
a=Path('src/main/resources/assets/orbitalcannon')
d=Path('src/main/resources/data/orbitalcannon/recipe')
m=Path('src/main/java/com/example/orbitalcannon')
names=('seraph_blade','event_horizon_bow','void_scythe','aegis_shield')
lang=json.loads((a/'lang/en_us.json').read_text())
for i,name in enumerate(names):
    recipe=json.loads((d/(name+'.json')).read_text())
    assert recipe['result']['id']=='orbitalcannon:'+name
    assert set(''.join(recipe['pattern']).replace(' ',''))==set(recipe['key'])
    item=json.loads((a/'items'/(name+'.json')).read_text())
    assert item['model']['model']=='orbitalcannon:item/'+name
    mesh=json.loads((a/'models/item'/(name+'.json')).read_text())
    assert 30<=len(mesh['elements'])<=60
    for part in mesh['elements']:
        assert all(-16<=x<y<=32 for x,y in zip(part['from'],part['to']))
        assert len(part['faces'])==6
        if 'rotation' in part:assert part['rotation']['angle'] in (-45,-22.5,22.5,45)
        for face in part['faces'].values():assert all(0<=n<=16 for n in face['uv'])
    assert 'item.orbitalcannon.'+name in lang
    assert 'tooltip.orbitalcannon.divine.'+str(i)+'.stats' in lang
s=(m/'DivineArsenal.java').read_text()
assert 'e instanceof Mob mob&&mob.isAlive()&&!RiftArmor.fullSet(mob)' in s
assert 'ServerLivingEntityEvents.ALLOW_DAMAGE' in s
assert 'FLIGHTS.size()>=DivineBalance.MAX_BOLTS' in s
assert 'ClipContext.Block.COLLIDER' in s and 'p.hasLineOfSight(mob)' in s
assert 'if(amount>ward.hp)' in s and 'ward.hp-=amount' in s
assert 'addCooldown(' not in s and 'sendParticles(' not in s and 'setBlock(' not in s
mod=(m/'OrbitalCannonMod.java').read_text()
assert all(x in mod for x in ('DivineArsenal.register()','DivineArsenal.tick()','DivineArsenal.clear()'))
print('PASS divine models, recipes, all-mob combat, bounded projectiles and directional wards (source checks)')
