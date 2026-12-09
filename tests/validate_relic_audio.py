from pathlib import Path
import json,struct,zipfile,hashlib
root=Path('src/main/resources/assets/orbitalcannon')
sounds=json.loads((root/'sounds.json').read_text())
lang=json.loads((root/'lang/en_us.json').read_text())
durations={"spear_charge":1.2,"spear_impact":2.4,"halo_open":0.9,"halo_pulse":0.44,"halo_deflect":0.22,"halo_close":0.78,"choir_charge":1.8,"choir_release":1.65,"cherub_deploy":0.95,"cherub_bolt":0.22,"cherub_final":1.35,"rift_lock":0.5,"rift_commit":0.82,"rift_cancel":0.34,"relic_reject":0.25}
jars=[p for p in Path('build/libs').glob('*.jar') if not p.name.endswith('-sources.jar')]
assert jars, 'missing mod jar'
jar=max(jars,key=lambda p:p.stat().st_mtime)
with zipfile.ZipFile(jar) as z:
    prefix='assets/orbitalcannon/sounds/anime/'
    oggs=[n for n in z.namelist() if n.startswith(prefix) and n.endswith('.ogg')]
    assert len(oggs)==34, oggs
    hashes=set()
    for name,duration in durations.items():
        data=z.read(prefix+name+'.ogg')
        assert data[:4]==b'OggS' and len(data)>1000
        pos=0; last=0
        while pos<len(data):
            assert data[pos:pos+4]==b'OggS'
            granule=struct.unpack_from('<Q',data,pos+6)[0]
            if granule!=2**64-1:last=granule
            segments=data[pos+26]
            pos+=27+segments+sum(data[pos+27:pos+27+segments])
        assert pos==len(data)
        i=data.index(b'\x01vorbis')
        assert data[i+11]==1 and struct.unpack_from('<I',data,i+12)[0]==44100
        assert abs(last/44100-duration)<.03,(name,last/44100,duration)
        hashes.add(hashlib.sha256(data).digest())
    assert len(hashes)==15
    for event in ["relic_spear","spear_impact","relic_halo","halo_pulse","halo_deflect","halo_close","relic_choir","choir_release","relic_cherub","cherub_bolt","cherub_final","rift_lock","rift_commit","rift_cancel","relic_reject"]:
        e=sounds[event];assert e['subtitle'] in lang
        asset=e['sounds'][0]
        assert 16<=asset['attenuation_distance']<=64
        assert prefix+asset['name'].split('/')[-1]+'.ogg' in oggs
    for name,duration in {"blade_slash":0.52,"bow_fire":0.43,"bow_hit":0.75,"scythe_sweep":0.85,"aegis_open":0.65,"aegis_block":0.3,"aegis_close":0.56}.items():
        data=z.read(prefix+name+'.ogg')
        assert data[:4]==b'OggS' and len(data)>1000
        i=data.index(b'\x01vorbis')
        assert data[i+11]==1 and struct.unpack_from('<I',data,i+12)[0]==44100
        pos=0; last=0
        while pos<len(data):
            assert data[pos:pos+4]==b'OggS'
            granule=struct.unpack_from('<Q',data,pos+6)[0]
            if granule!=2**64-1:last=granule
            segments=data[pos+26]
            pos+=27+segments+sum(data[pos+27:pos+27+segments])
        assert pos==len(data) and abs(last/44100-duration)<.03
        hashes.add(hashlib.sha256(data).digest())
        assert sounds[name]['subtitle'] in lang
    assert len(hashes)==22
print('PASS 34 packaged OGGs, 22 distinct new original mono 44.1 kHz cues, durations and subtitles')
