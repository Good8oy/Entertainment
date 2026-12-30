data={}
O=Vector((0,0,0));A=0
def pose(x=0,y=0,z=0,angle=0):
 global O,A
 O=Vector((x,y,z));A=angle
def insert(vv,ff,mat):
 v,f=data.setdefault(mat,([],[]));k=len(v)
 c=cos(A);ss=sin(A);x,y,z=O
 v.extend((x+c*i-ss*j,y+ss*i+c*j,z+l) for i,j,l in vv)
 f.extend(tuple(k+t for t in face) for face in ff)
cube=[(0,3,2,1),(4,5,6,7),(0,1,5,4),(1,2,6,5),(2,3,7,6),(3,0,4,7)]
def box(x,y,z,w,d,h,m,q=0):
 c=cos(q);si=sin(q)
 insert([(x+c*i*w*.5-si*j*d*.5,y+si*i*w*.5+c*j*d*.5,z+l*h*.5) for l in [-1,1] for i,j in [(-1,-1),(1,-1),(1,1),(-1,1)]],cube,m)
def rod(p0,p1,r,m,n=8,r1=None):
 v=Vector(p1)-Vector(p0);d=v.normalized()
 a=d.orthogonal().normalized();b=d.cross(a)
 if r1==None:r1=r
 pts=[Vector(p)+rr*(a*cos(2*pi*j/n)+b*sin(2*pi*j/n)) for p,rr in [(p0,r),(p1,r1)] for j in range(n)]
 fs=[(j,(j+1)%n,n+(j+1)%n,n+j) for j in range(n)]+[tuple(reversed(range(n))),tuple(range(n,n*2))]
 insert(pts,fs,m)
def shaft(x,y,z,r,h,m,n=32):rod((x,y,z-h*.5),(x,y,z+h*.5),r,m,n)
def band(r,width,z,h,m,n=120,a=0,arc=2*pi):
 pts=[];fs=[]
 for i in range(n+1):
  q=a+i*arc/n
  for radius,l in [(r-width/2,z-h/2),(r+width/2,z-h/2),(r+width/2,z+h/2),(r-width/2,z+h/2)]:pts.append((radius*cos(q),radius*sin(q),l))
  if i:
   k=4*(i-1)
   for j in range(4):fs.append((k+j,k+4+j,k+4+(j+1)%4,k+(j+1)%4))
 if arc<6.28:fs.extend([(0,1,2,3),(4*n+3,4*n+2,4*n+1,4*n)])
 insert(pts,fs,m)
def finish(name,col,par,bev=0):
 for m,(v,f) in data.items():
  mesh=bpy.data.meshes.new(name);mesh.from_pydata(v,[],f);mesh.update();mesh.materials.append(m)
  obj=bpy.data.objects.new(name+' / '+m.name.split(' | ')[-1],mesh);col.objects.link(obj);obj.parent=par
  if par!=lift:show_after(obj,1369)
  if bev and len(v)<28000:
   mod=obj.modifiers.new('Chamfers','BEVEL');mod.width=bev;mod.segments=2;mod.limit_method='ANGLE';mod.angle_limit=.6
 data.clear();pose()

