"""Create an editable Blender scene plus a static, bounded Minecraft preview GLB.
Run inside Blender (not standalone Python): blender --background --python this_file -- --output DIR
"""
import argparse
import math
import sys
from pathlib import Path
import bpy
from mathutils import Vector, Euler

def material(name,rgb,emission=0,metallic=0):
    m=bpy.data.materials.new(name);m.diffuse_color=(*rgb,1);m.use_nodes=True
    bs=m.node_tree.nodes.get('Principled BSDF')
    bs.inputs['Base Color'].default_value=(*rgb,1)
    bs.inputs['Roughness'].default_value=.29
    bs.inputs['Metallic'].default_value=metallic
    bs.inputs['Emission Color'].default_value=(*rgb,1)
    bs.inputs['Emission Strength'].default_value=emission
    return m

def ring(name,r,w,h,tilt,mat,phase=0,segments=128,sides=6):
    # Smooth warped elliptical cross-section, not rectangular/cuboid segments.
    verts=[];faces=[]
    for i in range(segments):
        a=math.tau*i/segments
        radius=r+.018*math.sin(3*a+phase)+.009*math.sin(7*a-phase)
        z=.018*math.sin(2*a+phase)
        width=w*(.83+.17*math.sin(5*a+phase))
        for j in range(sides):
            b=math.tau*j/sides
            rr=radius+width*math.cos(b)
            verts.append((rr*math.cos(a),rr*math.sin(a),z+h*math.sin(b)))
        for j in range(sides):
            faces.append((i*sides+j,((i+1)%segments)*sides+j,((i+1)%segments)*sides+(j+1)%sides,i*sides+(j+1)%sides))
    mesh=bpy.data.meshes.new(name);mesh.from_pydata(verts,[],faces);mesh.update()
    obj=bpy.data.objects.new(name,mesh);bpy.context.collection.objects.link(obj)
    obj.rotation_euler=Euler(tuple(math.radians(x) for x in tilt),'XYZ')
    obj.data.materials.append(mat)
    for poly in mesh.polygons:poly.use_smooth=True
    return obj

def aim(obj,point):
    obj.rotation_euler=(Vector(point)-obj.location).to_track_quat('-Z','Y').to_euler()

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('--output',type=Path,default=Path('asset-studio/blender/eden_apple'))
    parser.add_argument('--render',action='store_true',help='Also render the studio PNG using EEVEE')
    args=parser.parse_args(sys.argv[sys.argv.index('--')+1:] if '--' in sys.argv else [])
    out=args.output.resolve();out.mkdir(parents=True,exist_ok=True)
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene=bpy.context.scene
    black=material('01 | Event horizon',(.001,.0006,.002))
    white=material('02 | White-hot inner rim',(.86,.66,1),4)
    purple=material('03 | Ionized violet',(.29,.034,.92),3.2)
    blue=material('04 | Cobalt plasma',(.034,.24,.85),2.5)
    cyan=material('05 | Spectral cyan',(.13,.68,1),3)
    deep=material('06 | Deep accretion stream',(.105,.018,.28),1.3)
    bpy.ops.mesh.primitive_uv_sphere_add(segments=64,ring_count=32,radius=.285)
    core=bpy.context.object;core.name='Event horizon | smooth sphere';core.data.materials.append(black)
    for p in core.data.polygons:p.use_smooth=True
    parts=[core];spins=[]
    for name,r,w,h,tilt,mat,phase in [
        ('Photon ring',.302,.014,.009,(20,-12,4),white,0),
        ('Inner accretion',.348,.028,.012,(20,-12,4),purple,.4),
        ('Hot plasma filament',.391,.011,.007,(20,-12,4),white,2),
        ('Main accretion ribbon',.430,.039,.012,(20,-12,4),deep,1),
        ('Outer cobalt filament',.485,.013,.008,(20,-12,4),blue,2.5),
        ('Counter-orbit',.521,.007,.007,(-38,26,12),cyan,1.6),
        ('Outer violet filament',.554,.009,.006,(20,-12,4),purple,3.4),
    ]:
        o=ring(name,r,w,h,tilt,mat,phase);parts.append(o);spins.append(o)
    # Export before adding animation: native EHM preview intentionally supports static opaque triangles only.
    bpy.ops.object.select_all(action='DESELECT')
    for obj in parts:obj.select_set(True)
    bpy.context.view_layer.objects.active=core
    triangles=0
    for obj in parts:
        obj.data.calc_loop_triangles();triangles+=len(obj.data.loop_triangles)
    if triangles>24000:raise RuntimeError('Minecraft triangle budget exceeded')
    bpy.ops.export_scene.gltf(filepath=str(out/'eden_apple.glb'),export_format='GLB',use_selection=True,export_animations=False,export_skins=False)
    print(f'Minecraft static GLB: {triangles} triangles')
    # Editable animation hierarchy in Blender. It is not exported as GeckoLib.
    root=bpy.data.objects.new('EDEN | hover rig',None);scene.collection.objects.link(root)
    for o in parts:o.parent=root
    for frame,z in [(1,0),(31,.06),(61,0),(91,-.06),(121,0)]:
        root.location.z=z;root.keyframe_insert(data_path='location',frame=frame)
    for i,o in enumerate(spins):
        base=o.rotation_euler.copy()
        o.rotation_euler=base;o.keyframe_insert(data_path='rotation_euler',frame=1)
        o.rotation_euler=base.copy();o.rotation_euler.rotate_axis('Z',math.tau*(-1 if i%2 else 1))
        # Explicit Euler Z key preserves the full revolution rather than quaternion shortest path.
        o.rotation_euler.z=base.z+math.tau*(-1 if i%2 else 1)
        o.keyframe_insert(data_path='rotation_euler',frame=121)
    scene.frame_start=1;scene.frame_end=120;scene.render.fps=30;scene.frame_set(1)
    bpy.ops.object.camera_add(location=(1.65,-2.6,1.18))
    cam=bpy.context.object;aim(cam,(0,0,0));cam.data.type='ORTHO';cam.data.ortho_scale=1.5;scene.camera=cam
    scene.world=bpy.data.worlds.new('Near-black studio');scene.world.use_nodes=True
    scene.world.node_tree.nodes['Background'].inputs[0].default_value=(.006,.003,.013,1)
    scene.world.node_tree.nodes['Background'].inputs[1].default_value=.25
    scene.render.engine='BLENDER_EEVEE';scene.render.resolution_x=1200;scene.render.resolution_y=1200;scene.render.resolution_percentage=100
    scene.render.filepath=str(out/'eden_apple_preview.png')
    bpy.ops.wm.save_as_mainfile(filepath=str(out/'eden_apple.blend'))
    if args.render:bpy.ops.render.render(write_still=True)
    print('Editable studio:',out/'eden_apple.blend')
if __name__=='__main__':main()
