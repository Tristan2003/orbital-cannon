from pathlib import Path
import json
a=Path('src/main/resources/assets/orbitalcannon')
d=Path('design-packs/retired-recipes')
m=Path('src/main/java/com/example/orbitalcannon')
names=('seraph_blade','event_horizon_bow','void_scythe','aegis_shield')
lang=json.loads((a/'lang/en_us.json').read_text())
for i,name in enumerate(names):
    recipe=json.loads((d/(name+'.json')).read_text())
    assert recipe['result']['id']=='orbitalcannon:'+name
    assert set(''.join(recipe['pattern']).replace(' ',''))==set(recipe['key'])
    item=json.loads((a/'items'/f'{name}.json').read_text())
    if name=='event_horizon_bow':
        assert item['model']['property']=='minecraft:using_item'
        assert item['model']['on_false']['model']=='orbitalcannon:item/'+name
        assert item['model']['on_true']['property']=='minecraft:use_duration'
        for stage in range(3):
            draw=json.loads((a/'models/item'/f'event_horizon_bow_draw_{stage}.json').read_text())
            assert len(draw['elements'])==41
    elif name=='void_scythe' and item['model'].get('model',{} )=={'type':'orbitalcannon:gpu_scythe'}:
        assert item['model']['type']=='minecraft:special' and item['model']['base'] in {'orbitalcannon:item/void_scythe_gpu_'+v for v in ('display','outward','forward','backward')}
    elif name=='void_scythe' and (a/'weapon_mesh/desolate_scythe_source.json').exists() and item['model'].get('type')=='minecraft:special':
        assert item['model']=={'type':'minecraft:special','base':'orbitalcannon:item/void_scythe_native_display','model':{'type':'orbitalcannon:weapon_mesh','mesh':'orbitalcannon:weapon_mesh/void_scythe.ehm'}}
        assert (a/'weapon_mesh/void_scythe.ehm').exists()
        assert (a/'textures/weapon_mesh/scythe_0.png').exists()
    else:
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
assert 'ward.hp' not in s and 'w.ticks' not in s and 'SHIELD_HP' not in s
assert 'addCooldown(' not in s and 'sendParticles(' not in s and 'setBlock(' not in s
mod=(m/'OrbitalCannonMod.java').read_text()
assert all(x in mod for x in ('DivineArsenal.register()','DivineArsenal.tick(server)','DivineArsenal.clear()'))
print('PASS divine models, recipes, all-mob combat, bounded projectiles and directional wards (source checks)')

assert 'player.startUsingItem(hand)' in s and 'ItemUseAnimation.BOW' in s
assert 'boolean releaseUsing(' in s and 'power<.1' in s
assert 'w.owner.isShiftKeyDown()' in s and '!WARDS.containsKey(p.getUUID())' in s
assert 'ATTACKS_THIS_TICK.add(p.getUUID())' in mod
assert 'isAttackRelic(item)' in mod and 'EdenAppleItem.attack(level,p,p.getMainHandItem())' in mod
assert 'CelestialArsenal.Kind.JUDGEMENT' in (m/'EdenAppleItem.java').read_text()
assert 'Kind.JUDGEMENT)return InteractionResult.PASS' in (m/'CelestialRelicItem.java').read_text()
mixin=Path('src/client/java/com/example/orbitalcannon/mixin/RelicAttackMixin.java').read_text()
assert 'startAttack()Z' in mixin and 'continueAttack(Z)V' in mixin
assert 'ClientPlayNetworking.send(new RelicAttackPayload(1))' in mixin
print('PASS melee attack routing, native bow release and sneak-only ward (source checks)')

gpu=Path('src/client/java/com/example/orbitalcannon/client/CelestialGpu.java').read_text()
assert 'shieldFx(' not in s and 'shieldState(ward,AegisStatePayload.HIT)' in s
assert '++w.heartbeat>=DivineBalance.SHIELD_HEARTBEAT_TICKS' in s and 'shieldState(ward,AegisStatePayload.OPEN)' in s
assert 'shieldState(w,AegisStatePayload.CLOSE)' in s
assert 'AegisStatePayload.TYPE' in mod
assert 'player.getEyePosition(partial)' in gpu and 'player.getViewVector(partial)' in gpu
assert 'player.getViewYRot(partial)' in gpu
assert 'CelestialMesh.aegis(ward,w.opening(),w.strength(),w.flash())' in gpu
assert 'frames.isEmpty()&&rays.isEmpty()&&shields.isEmpty()' in gpu
assert 'wards.clear()' in gpu
print('PASS entity-anchored Aegis state, interpolated eye pose and persistent mesh (source checks)')

assert 'p.remaining()' not in gpu and 'w.remaining()' not in gpu
assert 'w.id()!=local.getId()' in gpu
assert 'Unlimited frontal absorption' in lang['tooltip.orbitalcannon.divine.3.stats']
assert 'aegis_state_v2' in (m/'network/AegisStatePayload.java').read_text()
print('PASS indefinite sneak-held ward, no depletion or timer, active state protocol')

assert 'DivineVisualPayload.TYPE' in mod
assert 'DivineVisualPayload.BLADE,eye,eye.add(dir)' in s
assert 'DivineVisualPayload.SCYTHE' in s and 'DivineVisualPayload.FLIGHT' in s
assert 'DivineVisualPayload.IMPACT' in s and 'DivineVisualPayload.CANCEL' in s
assert 'CelestialBoltPayload' not in s
assert 's.from().lerp(s.to(),Math.min(1,elapsed))' in gpu
assert 'CelestialMesh.divine(divineSink(light,f,camera)' in gpu
assert 'CelestialMesh.divineShadow(divineSink(shadow,f,camera)' in gpu
assert 'divine.size()>=48' in gpu and 'divine.clear()' in gpu
assert 'fields.add(new CelestialOptics.Lens' in gpu
assert 'divineFrames.isEmpty()' in gpu
print('PASS dedicated divine geometry, interpolated projectile snapshots, impact and bounded optical integration (source checks)')

assert 'visualOrigin.add(aim.scale(16))' in s
assert 'horizontal.dot(flat.normalize())' in s
assert 'DivineAimFrame.basis(dir.x,dir.y,dir.z)' in gpu
assert 'level.getEntity(s.ownerId())' in gpu and 'extractDivine(ctx.level(),partial,now)' in gpu
assert 'dir=player.getViewVector(partial).normalize()' in gpu
assert 'divine_visual_v2' in (m/'network/DivineVisualPayload.java').read_text()
print('PASS scythe effect tracks caster aim each extraction; original damage cone retained')
