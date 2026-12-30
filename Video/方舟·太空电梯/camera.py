# Corrections measured at 24 fps. Rotate around the car first, then apply lens and framing trims.
def curves(o,prop):
 ad=o.animation_data
 return sorted([k for k in ad.action.layers[0].strips[0].channelbag(ad.action_slot).fcurves if k.data_path==prop],key=lambda k:k.array_index)
def at(o,p):
 lines=curves(o,p)
 return lambda f: [l.evaluate(f) for l in lines]
def blend(f,pts):
 for a,b in zip(pts,pts[1:]):
  if f<=b[0]:
   u=max(0,min(1,(f-a[0])/(b[0]-a[0])));u=u*u*(3-2*u)
   return tuple(x+(y-x)*u for x,y in zip(a[1:],b[1:]))
 return tuple(pts[-1][1:])
# Focal length factor, horizontal / vertical film offset, pitch, orbit around world Z and roll (degrees)
controls=[
(1,.954,.007,.005,-.7,0,-.9),(36,.969,-.001,.002,-2,0,-.7),(77,.98,0,-.002,1,0,0),
(111,.99,0,-.004,1,0,0),(154,1.015,0,-.012,1.7,0,0),(187,1.034,0,-.019,1.6,0,0),
(227,.964,.008,-.022,4.8,0,0),(256,.91,.012,-.027,5.7,0,0),(282,.966,.006,-.027,2,0,0),
(307,.994,-.004,-.019,.8,1,0),(350,.95,.02,-.013,-1,1,-1.5),(398,.905,.01,-.014,0,0,-2.8),
(432,.918,.003,-.002,0,0,-3.6),(480,.953,0,.01,0,0,-1.6),(532,1.002,.003,.002,-2,1,0),
(590,.94,0,-.002,.5,0,0),(645,.867,-.003,-.016,0,-3,1.3),(718,.938,-.006,-.005,0,-1,0),
(764,.969,.01,.003,-1,-.8,-.5),(812,.91,.005,.012,-5,3.8,.7),(846,.925,.003,.006,-2.25,2,0),
(922,.937,0,0,0,-2.4,-1),(976,.963,-.001,-.005,1.6,-4,0),(1058,.974,-.015,-.009,1.6,-2,0),
(1164,.982,-.017,-.001,.5,-4.2,0),(1240,.985,-.007,0,0,-2,.5),(1305,.999,-.004,.008,0,0,0),
(1380,.906,-.01,.009,0,-2,-2),(1455,.925,-.023,-.01,-1,-2,1),(1513,.853,-.05,-.036,5.3,-3,1),
(1588,.921,-.009,-.018,1,0,1.3),(1676,.833,-.012,-.04,3.2,0,1.2),(1712,.895,.001,-.02,-.4,0,0),
(1760,1.012,.004,-.057,-.25,1,0),(1810,1.015,-.001,-.029,0,0,0),(1885,1.063,0,.013,.32,0,0),
(1940,1.043,0,.015,.12,0,0),(1980,1.062,.002,.017,.05,0,0),(2032,1.038,.018,.026,0,0,-2),
(2094,.955,-.024,.004,0,0,-.7),(2161,.977,.019,-.008,0,0,0),(2233,.961,.021,-.002,0,0,0),
(2308,.973,.01,0,0,0,0),(2360,.969,.004,0,0,0,0),(2430,.953,.008,0,0,0,0),(2510,.976,.006,.004,0,0,0),(2549,.98,.005,.002,0,0,0)]
def adjust():
 pos=at(c,'location');rot=at(c,'rotation_quaternion');ori=at(lift,'location');ln=at(c.data,'lens');sh=at(c.data,'shift_x')
 rows=[]
 for f in range(1,2550):
  fl,dx,dy,tilt,az,roll=blend(f,controls)
  pivot=Vector(ori(f));q=Quaternion(rot(f)).normalized()
  dr=Quaternion((0,0,1),radians(az))@Quaternion(q@Vector((1,0,0)),radians(tilt))
  rows.append((f,pivot+dr@(Vector(pos(f))-pivot),dr@q@Quaternion((0,0,1),radians(roll)),ln(f)[0]*fl,sh(f)[0]+dx,dy))
 for f,pt,orient,fl,x,y in rows:
  key(c,'location',f,pt);key(c,'rotation_quaternion',f,orient)
  key(c.data,'lens',f,fl);key(c.data,'shift_x',f,x);key(c.data,'shift_y',f,y)
adjust()
for f,v in [(1,.1),(98,.1),(135,6),(208,6),(220,3),(253,.1),(2549,.1)]:key(c.data,'clip_start',f,v)

