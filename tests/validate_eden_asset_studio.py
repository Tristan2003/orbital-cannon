"""Test the safe round-trip and static polygon export without requiring GUI software."""
import copy, hashlib, importlib.util, json, struct, sys, tempfile, zipfile
from pathlib import Path
import numpy as np
import trimesh
from PIL import Image
ROOT=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT/'tools'))
import eden_asset_studio as studio
import import_weapon_mesh as mesh
with tempfile.TemporaryDirectory() as directory:
    tmp=Path(directory)
    folder=tmp/'blockbench'
    before={name:hashlib.sha256((studio.ASSETS/path).read_bytes()).hexdigest() for name,path in studio.FILES.items()}
    studio.export(folder);studio.install(folder,apply=False)
    for name,path in studio.FILES.items():
        assert hashlib.sha256((folder/name).read_bytes()).hexdigest()==before[name]
        assert hashlib.sha256((studio.ASSETS/path).read_bytes()).hexdigest()==before[name]
    try:studio.export(folder)
    except ValueError:pass
    else:raise AssertionError('Export overwrote working files')
    anim=folder/'eden_apple.animation.json';original=anim.read_bytes()
    broken=json.loads(original);del broken['animations']['eden.attack'];anim.write_text(json.dumps(broken))
    try:studio.validate(folder)
    except ValueError:pass
    else:raise AssertionError('Missing clip accepted')
    anim.write_bytes(original)
    geo=folder/'eden_apple.geo.json';original=geo.read_bytes()
    broken=json.loads(original);broken['minecraft:geometry'][0]['bones'][0]['parent']='root';geo.write_text(json.dumps(broken))
    try:studio.validate(folder)
    except ValueError:pass
    else:raise AssertionError('Cyclic bone accepted')
    geo.write_bytes(original)
    # Real GLB 2.0 fixture: smooth sphere and toroidal accretion ring.
    core=trimesh.creation.icosphere(subdivisions=3,radius=.285)
    ring=trimesh.creation.torus(major_radius=.45,minor_radius=.018,major_sections=96,minor_sections=8)
    scene=trimesh.Scene()
    for obj,name,color in [(core,'core',(2,1,5,255)),(ring,'ring',(190,110,255,255))]:
        obj.visual=trimesh.visual.TextureVisuals(uv=np.zeros((len(obj.vertices),2)),material=trimesh.visual.material.PBRMaterial(baseColorFactor=color))
        scene.add_geometry(obj,node_name=name,geom_name=name)
    glb=tmp/'eden_apple.glb';glb.write_bytes(scene.export(file_type='glb'))
    pack=tmp/'eden-preview.zip'
    mesh.import_glb(glb,pack,'Event Horizon','original regression mesh','MIT',item='eden_apple')
    with zipfile.ZipFile(pack) as z:
        ns='assets/orbitalcannon/'
        item=json.loads(z.read(ns+'items/eden_apple.json'))
        assert item['model']['base']=='orbitalcannon:item/eden_apple'
        assert item['model']['model']['mesh']=='orbitalcannon:weapon_mesh/eden_apple.ehm'
        assert all('void_scythe' not in p for p in z.namelist())
        data=z.read(ns+'weapon_mesh/eden_apple.ehm')
        assert data[:4]==b'EHM1'
        n=struct.unpack_from('>i',data,4)[0];pos=8;vertices=[];total=0
        for i in range(n):
            size=struct.unpack_from('>H',data,pos)[0];pos+=2
            tex=data[pos:pos+size].decode();pos+=size
            emissive,count=struct.unpack_from('>?i',data,pos);pos+=5
            assert emissive and count%3==0 and tex.startswith('textures/weapon_mesh/eden_')
            assert ns+tex in z.namelist()
            v=np.frombuffer(data,dtype='>f4',count=count*8,offset=pos).reshape(-1,8)
            assert np.isfinite(v).all()
            vertices.append(v[:,:3]);total+=count//3;pos+=count*32
        assert pos==len(data) and 0<total<=24000
        xyz=np.concatenate(vertices);lo=xyz.min(0);hi=xyz.max(0)
        assert np.allclose((lo+hi)/2,[.5,.94,.5],atol=1e-5) and np.isclose(max(hi-lo),.86,atol=1e-5)
    # Animated fixture has the same object naming and glTF-local spin axis contract.
    scene=trimesh.Scene()
    for obj,name,color in [(core,'Event horizon | smooth sphere',(2,1,5,255)),(ring,'Photon ring',(190,110,255,255))]:
        obj.visual=trimesh.visual.TextureVisuals(uv=np.zeros((len(obj.vertices),2)),material=trimesh.visual.material.PBRMaterial(baseColorFactor=color))
        scene.add_geometry(obj,node_name=name,geom_name=name)
    glb.write_bytes(scene.export(file_type='glb'))
    animated=tmp/'eden-animated.zip'
    mesh.import_glb(glb,animated,'Event Horizon','animated regression mesh','MIT',item='eden_apple',animated=True)
    with zipfile.ZipFile(animated) as z:
        item=json.loads(z.read(ns+'items/eden_apple.json'))
        assert item['model']['model']['type']=='orbitalcannon:eden_polygon'
        rig=z.read(ns+'weapon_mesh/eden_apple.eha')
        assert rig[:8]==b'EHA1'+struct.pack('>i',2) and len(rig)==36
        records=[struct.unpack_from('>Bbfff',rig,8+i*14) for i in range(2)]
        assert {(r[0],r[1]) for r in records}=={(0,0),(1,1)}
        assert all(np.isclose(np.linalg.norm(r[2:]),1) for r in records)
        fixture=ROOT/'build/eden-animated-test';fixture.mkdir(parents=True,exist_ok=True)
        (fixture/'mesh.ehm').write_bytes(z.read(ns+'weapon_mesh/eden_apple.ehm'))
        (fixture/'rig.eha').write_bytes(rig)
    compile((ROOT/'tools/blender_eden_apple.py').read_text(),'blender_eden_apple.py','exec')
    print('PASS studio round-trip, invalid export rejection, static smooth GLB conversion and bounded emissive Eden preview')
