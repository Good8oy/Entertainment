"""Build the cinema master from Ascent_HD.blend. Work in a fresh Blender process."""
import bpy,os,sys,math,random
from mathutils import Vector,Quaternion,Matrix
from math import sin,cos,pi,radians
from pathlib import Path
D=Path(__file__).resolve().parent
def read(f):exec(compile((D/f).read_text(encoding='utf-8-sig'),f,'exec'),globals())
read('gpu.py')
s=bpy.context.scene;s.name="SEV-02 • The ascent  /  1440"
r=s.render;c=s.camera;cy=s.cycles;obj=bpy.data.objects;mat=bpy.data.materials
s.frame_set(121)
lift=next(o for o in s.objects if o.name.startswith('SEV-02'))
base=obj['07 | transfer reference'];spin=obj['Centrifuge | inner drum'];hub=obj['Annulus | bearing']
def group(name):
 col=bpy.data.collections.new(name);s.collection.children.link(col);return col
def key(o,n,f,x):
 setattr(o,n,x);o.keyframe_insert(data_path=n,frame=f)
def show_after(o,f):
 key(o,'hide_render',1,True);key(o,'hide_render',f,False)
def surface(name,color,metal,rough,emit=0):
 m=mat.new(name);m.use_nodes=True;p=m.node_tree.nodes.get('Principled BSDF')
 for k,v in [('Base Color',color),('Metallic',metal),('Roughness',rough),('Emission Color',color),('Emission Strength',emit)]:p.inputs[k].default_value=v
 return m
read('geometry.py')
read('hardware.py')
read('camera.py')
read('lighting.py')
r.resolution_x=2560;r.resolution_y=1440;r.resolution_percentage=100
r.image_settings.color_mode='RGB';r.image_settings.compression=0
r.use_motion_blur=True;r.motion_blur_shutter=.118
cy.filter_width=1.10;cy.samples=14;cy.adaptive_min_samples=5;cy.adaptive_threshold=.078
cy.use_adaptive_sampling=True;cy.use_denoising=True;cy.denoiser='OPTIX'
cy.volume_step_rate=7;cy.volume_max_steps=32
r.use_persistent_data=True;r.filepath='//frames/';s.frame_set(435)
bpy.context.preferences.filepaths.save_version=0
args=sys.argv[sys.argv.index('--')+1:] if '--' in sys.argv else []
if 'test' in args:
 if 'draft' in args:r.resolution_percentage=40;cy.samples=6;cy.adaptive_min_samples=3
 for f in [int(k) for k in args if k.isdigit()]:
  s.frame_set(f);s.render.filepath=str(D/'test'/('%04d.png'%f));bpy.ops.render.render(write_still=True)
else:bpy.ops.wm.save_as_mainfile(filepath=str(D/'Cinema.blend'))

