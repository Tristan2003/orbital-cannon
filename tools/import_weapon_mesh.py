"""Convert a triangulated, static GLB into an optional Event Horizon EHM1 item pack.
Supports indexed/nonindexed triangles, multiple opaque materials, embedded base-color
images, node transforms and normal/UV attributes. Unsupported features fail explicitly.
Requires numpy, Pillow, trimesh. Does not use the network or fetch models.
"""
import argparse, io, json, struct, zipfile, hashlib
from pathlib import Path
import numpy as np
from PIL import Image
import trimesh

MAX_TRIANGLES=24000
NS='assets/orbitalcannon/'
def emit_pack(parts, out, metadata, item='void_scythe', rigs=None):
    if item not in ('void_scythe','eden_apple'):raise ValueError('Unsupported item')
    if not 1<=len(parts)<=32: raise ValueError('Expected 1–32 materials')
    total=sum(len(p[0]) for p in parts)
    if not 0<total<=MAX_TRIANGLES*3: raise ValueError('Triangle budget exceeded')
    data=io.BytesIO()
    data.write(b'EHM1'+struct.pack('>i',len(parts)))
    files={}
    for i,(vertices,image) in enumerate(parts):
        vertices=np.asarray(vertices,dtype=np.float32)
        if vertices.ndim!=2 or vertices.shape[1]!=8 or len(vertices)%3 or not np.isfinite(vertices).all(): raise ValueError('Invalid vertex stream')
        prefix='scythe' if item=='void_scythe' else 'eden'
        path=f'textures/weapon_mesh/{prefix}_{i}.png'
        raw=path.encode('ascii')
        data.write(struct.pack('>H',len(raw))+raw+struct.pack('>?i',item=='eden_apple',len(vertices)))
        data.write(vertices.astype('>f4').tobytes())
        image=image.convert('RGBA')
        image.thumbnail((2048,2048),Image.Resampling.LANCZOS)
        buf=io.BytesIO();image.save(buf,format='PNG')
        files[NS+path]=buf.getvalue()
    files[NS+f'weapon_mesh/{item}.ehm']=data.getvalue()
    files[NS+f'items/{item}.json']=json.dumps({'model':{'type':'minecraft:special','base':'orbitalcannon:item/'+item,'model':{'type':'orbitalcannon:weapon_mesh','mesh':'orbitalcannon:weapon_mesh/'+item+'.ehm'}},**({'hand_animation_on_swap':False} if item=='eden_apple' else {})},indent=2)
    files['pack.mcmeta']=json.dumps({'pack':{'description':'Event Horizon | Native '+item.replace('_',' ').title()+' Preview','min_format':[97,1],'max_format':[97,1]}})
    if rigs is not None:
        if item!='eden_apple' or len(rigs)!=len(parts):raise ValueError('Invalid animated part list')
        if sum(role==0 for role,*_ in rigs)!=1:raise ValueError('Animated Eden requires exactly one event horizon mesh')
        files[NS+'weapon_mesh/eden_apple.eha']=b'EHA1'+struct.pack('>i',len(rigs))+b''.join(struct.pack('>Bbfff',role,turns,*axis) for role,turns,axis in rigs)
        files[NS+'items/eden_apple.json']=json.dumps({'model':{'type':'minecraft:special','base':'orbitalcannon:item/eden_apple','model':{'type':'orbitalcannon:eden_polygon','mesh':'orbitalcannon:weapon_mesh/eden_apple.ehm','rig':'orbitalcannon:weapon_mesh/eden_apple.eha'}},'hand_animation_on_swap':False},indent=2)
        files['pack.mcmeta']=json.dumps({'pack':{'description':'Event Horizon | Animated Eden Apple','min_format':[97,1],'max_format':[97,1]}})
        metadata['animation']='GeckoLib float and ring driver snapshots; original GLB node spin axes'
    files['MODEL-SOURCE.json']=json.dumps(metadata,indent=2)
    out.parent.mkdir(parents=True,exist_ok=True)
    with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED) as z:
        for name,content in files.items():z.writestr(name,content)
    print(f'Wrote {out}: {total//3} triangles, {len(parts)} materials')

def diagnostic(out):
    # Original faceted crescent test: distinct slanted triangle geometry and normals.
    # Not final art or a third-party asset.
    verts=[]
    def tri(a,b,c):
        n=np.cross(np.subtract(b,a),np.subtract(c,a));n=n/np.linalg.norm(n)
        for p,uv in zip((a,b,c),((0,0),(1,0),(.5,1))):verts.append([*p,*n,*uv])
    # A long shaft with diamond cross-section, and a broad tapering crescent.
    cross=[(-.045,0),(0,.045),(.045,0),(0,-.045)]
    for i in range(4):
        x,z=cross[i];X,Z=cross[(i+1)%4];a=(x,-.95,z);b=(X,-.95,Z);c=(X,.7,Z);d=(x,.7,z)
        tri(a,b,c);tri(a,c,d)
    points=[(-.12,.72),(.12,.98),(.48,.94),(.87,.65),(1.05,.28),(.73,.52),(.43,.65),(.12,.64)]
    for i in range(1, len(points)-1):
        # Concave silhouette triangulated from the inner root on a diagnostic fan.
        a,b,c=[(*p,.025) for p in (points[0],points[i],points[i+1])]
        tri(a,b,c);tri((a[0],a[1],-.025),(c[0],c[1],-.025),(b[0],b[1],-.025))
    emit_pack([(verts,Image.new('RGBA',(4,4),(147,171,209,255)))],out,{'author':'Event Horizon','source':'original diagnostic geometry','purpose':'renderer smoke test only'})

def import_glb(path,out,author,source,license_name,item='void_scythe',animated=False):
    if animated and item!='eden_apple':raise ValueError('Animated route only supports Eden Apple')
    if path.stat().st_size>100*1024*1024:raise ValueError('GLB too large')
    raw=path.read_bytes()
    if len(raw)<20 or raw[:4]!=b'glTF' or struct.unpack_from('<I',raw,4)[0]!=2:raise ValueError('Expected GLB 2.0')
    n,typ=struct.unpack_from('<II',raw,12)
    if typ!=0x4e4f534a:raise ValueError('Missing GLB JSON chunk')
    doc=json.loads(raw[20:20+n])
    if doc.get('animations') or doc.get('skins') or doc.get('extensionsRequired'):raise ValueError('Animated/skinned/required-extension models not supported')
    if any('uri' in b for b in doc.get('buffers',[])) or any('uri' in i for i in doc.get('images',[])):raise ValueError('Only self-contained GLB accepted')
    if any(m.get('alphaMode','OPAQUE')!='OPAQUE' for m in doc.get('materials',[])):raise ValueError('Only opaque materials supported')
    if any(p.get('mode',4)!=4 or p.get('targets') for m in doc.get('meshes',[]) for p in m.get('primitives',[])):raise ValueError('Only static triangle primitives supported')
    scene=trimesh.load(io.BytesIO(raw),file_type='glb',force='scene',process=False)
    parts=[];rigs=[]
    for node in scene.graph.nodes_geometry:
        transform,name=scene.graph[node];mesh=scene.geometry[name].copy();mesh.apply_transform(transform)
        if len(mesh.faces)==0:continue
        if not hasattr(mesh.visual,'uv') or mesh.visual.uv is None:
            uv=np.zeros((len(mesh.vertices),2))
        else:uv=np.asarray(mesh.visual.uv)
        mat=getattr(mesh.visual,'material',None)
        img=getattr(mat,'baseColorTexture',None)
        if img is None:img=getattr(mat,'image',None)
        factor=getattr(mat,'baseColorFactor',None)
        if factor is None:factor=getattr(mat,'diffuse',[255,255,255,255])
        factor=np.asarray(factor,dtype=float)
        if factor.size!=4:factor=np.array([255,255,255,255])
        if factor.max()<=1:factor*=255
        if img is None:img=Image.new('RGBA',(4,4),tuple(np.clip(factor,0,255).astype(int)))
        else:
            pixels=np.asarray(img.convert('RGBA'),dtype=np.float32)*np.clip(factor/255,0,1)
            img=Image.fromarray(np.clip(pixels,0,255).astype(np.uint8),'RGBA')
        normals=np.asarray(mesh.vertex_normals)
        idx=mesh.faces.reshape(-1)
        # Trimesh UV convention is bottom-origin; PNG upload uses top-origin.
        verts=np.concatenate([mesh.vertices[idx],normals[idx],np.column_stack([uv[idx,0],1-uv[idx,1]])],axis=1)
        parts.append((verts,img))
        if animated:
            # Blender glTF exports Y-up; each node transform maps local Y (disk normal)
            # into the flattened geometry coordinate frame.
            label=str(node).lower().replace('_',' ').replace('-',' ')
            labels=(('event horizon',0,0),('photon ring',1,1),('inner accretion',1,-1),
                    ('hot plasma filament',1,2),('main accretion ribbon',2,1),
                    ('outer cobalt filament',2,-2),('counter orbit',3,1),('outer violet filament',2,2))
            match=next(((role,turns) for prefix,role,turns in labels if label.startswith(prefix)),None)
            if match is None:raise ValueError('Unrecognized animated part: '+str(node)+'; keep original Blender object names')
            axis=np.asarray(transform[:3,:3],dtype=float)@np.array([0.,1.,0.])
            norm=np.linalg.norm(axis)
            if not np.isfinite(norm) or norm<1e-6:raise ValueError('Invalid spin axis')
            rigs.append((*match,axis/norm))
    if not parts:raise ValueError('No triangles')
    if sum(len(v) for v,_ in parts)>MAX_TRIANGLES*3:raise ValueError('Triangle budget exceeded')
    xyz=np.concatenate([v[:,:3] for v,_ in parts]);lo=xyz.min(axis=0);hi=xyz.max(axis=0);span=float(max(hi-lo))
    if not np.isfinite(span) or span<=0:raise ValueError('Empty mesh extent')
    scale,center=(.86,np.array([.5,.94,.5])) if item=='eden_apple' else (1.9,.5)
    for verts,_ in parts:
        verts[:,:3]=(verts[:,:3]-(lo+hi)/2)*scale/span+center
    emit_pack(parts,out,{'author':author,'source':source,'license':license_name,'source_sha256':hashlib.sha256(raw).hexdigest(),'modifications':'Normalized scale and center, flattened static nodes, retained triangle positions/normals and UVs, baked base color factor, resized textures to <=2048. No PBR maps.'},item=item,rigs=rigs if animated else None)
def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('glb',type=Path,nargs='?');p.add_argument('--output',type=Path,default=Path('build/design-packs/native-scythe-prototype.zip'))
    p.add_argument('--item',choices=('void_scythe','eden_apple'),default='void_scythe')
    p.add_argument('--animated',action='store_true',help='Use GeckoLib-driven rigid polygon parts (Eden Apple only)')
    p.add_argument('--diagnostic',action='store_true');p.add_argument('--author');p.add_argument('--source');p.add_argument('--license')
    a=p.parse_args()
    if a.diagnostic:diagnostic(a.output)
    else:
        if not all((a.glb,a.author,a.source,a.license)):p.error('GLB import requires source, author and licence')
        import_glb(a.glb,a.output,a.author,a.source,a.license,item=a.item,animated=a.animated)
if __name__=='__main__':main()
