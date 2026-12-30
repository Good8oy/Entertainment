"""Export the lift's local triangles and per-frame camera, cable and nozzle positions for the color pass."""
import bpy,numpy as np,struct,os
from mathutils import Vector,Matrix,Quaternion
s=bpy.context.scene
root=next(o for o in s.objects if o.name.startswith('SEV-02'))
cam=s.camera
d=os.path.dirname(os.path.realpath(__file__))
def track(o,name,size):
 ad=o.animation_data
 fc=next(iter(ad.action.layers)).strips[0].channelbag(ad.action_slot).fcurves
 crvs=[fc.find(name,index=i) for i in range(size)]
 return lambda f:[c.evaluate(f) for c in crvs]
shift=track(cam.data,'shift_x',1)
sy=track(cam.data,'shift_y',1)
pos=track(cam,'location',3);rot=track(cam,'rotation_quaternion',4);lens=track(cam.data,'lens',1);car=track(root,'location',3)
v=[];tri=[];k=0
s.frame_set(433)
for o in root.children:
 if o.type!='MESH' or o.hide_render or not o.visible_camera or o.users_collection[0].name.startswith('13'):continue
 m=o.data
 m.calc_loop_triangles()
 a=np.empty(3*len(m.vertices),np.float32);m.vertices.foreach_get('co',a)
 tm=np.array(root.matrix_world.inverted()@o.matrix_world,dtype='f4')
 a=a.reshape(-1,3)@tm[:3,:3].T+tm[:3,3]
 b=np.empty(len(m.loop_triangles)*3,np.int32);m.loop_triangles.foreach_get('vertices',b)
 b=b.reshape(-1,3)
 areas=np.linalg.norm(np.cross(a[b[:,1]]-a[b[:,0]],a[b[:,2]]-a[b[:,0]]),axis=-1)
 v.append(a);tri.append(b[areas>.065]+k);k+=len(a)
vv=np.concatenate(v);tt=np.concatenate(tri)
ids,remap=np.unique(tt.reshape(-1),return_inverse=True)
jets=[o for o in root.children if o.name.startswith('Jet') and 'inner' in o.name]
print('Mask',len(ids),len(tt),len(jets))
rails=[]
for o in s.objects:
 if o.name.startswith('Tether') and ('Manganese' in o.name or 'Titanium' in o.name):
  a=np.array([tuple(o.matrix_world@Vector(k)) for k in o.bound_box])
  x,y,z=a.mean(0);rails.append((x,y,0,.5*(a[:,0].max()-a[:,0].min())))
print('rails',rails)
with open(os.path.join(d,'camera.bin'),'wb') as g:
 g.write(struct.pack('<4i',len(ids),len(tt),len(rails),len(jets)))
 vv[ids].astype('<f4').tofile(g);remap.astype('<i4').tofile(g)
 np.array(rails,dtype='<f4').tofile(g)
 np.array([list(o.location) for o in jets],dtype='<f4').tofile(g)
 for f in range(1,2550):
  m=Quaternion(rot(f)).to_matrix().transposed()
  p=m@(Vector(car(f))-Vector(pos(f)))
  k=lens(f)[0]*2560/cam.data.sensor_width
  mat=np.column_stack([np.array(m),np.array(p)])
  mat[0]*=k;mat[1]*=-k;mat[2]*=-1
  mat[0]-=2560*shift(f)[0]*mat[2]
  mat[1]+=2560*sy(f)[0]*mat[2]
  mat.astype('<f4').tofile(g)
  g.write(struct.pack('<f',k))



