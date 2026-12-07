from pathlib import Path
m=Path('src/main/java/com/example/orbitalcannon')
d=Path('src/client/java/com/example/orbitalcannon/client')
remote=(m/'OrbitalRemoteItem.java').read_text()
strike=(m/'OrbitalStrike.java').read_text()
hud=(d/'OrbitalCannonClient.java').read_text()
state=(d/'TargetHudState.java').read_text()
packet=(m/'network/RiftTargetPayload.java').read_text()
for text in (remote,strike):
    assert 'sendSystemMessage(' not in text
    assert 'ClientboundSetActionBarTextPacket' not in text
    assert 'announce(' not in text
assert 'OrbitalStrike.start(server,lock.pos(),sp)' in remote
assert 'LOCK_NS=20_000_000_000L' in remote
assert 'feedback(sp,lock,RiftTargetPayload.BUSY,now)' in remote
assert 'feedback(sp,null,RiftTargetPayload.COMMITTED,now)' in remote
assert 'rift_target_v2' in packet and 'RiftTargetPayload::event' in packet
assert 'world!=mc.level||player!=mc.player' in state
assert 'cinematic_hud' not in hud
assert 'replaceElement(id' in hud and 'original.extractRenderState(g,delta)' in hud
assert 'GpuProbe.realStrike()||GpuProbe.blackoutVisible()' in hud
print('PASS chat-free targeting, retained confirmation, feedback packet and cinematic HUD gating (source checks)')
