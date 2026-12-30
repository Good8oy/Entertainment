skin=group('26  |  Hull • seal & fittings')
radial=group('27  |  Station • pressure doors')
ink=mat['Gasket'];light=mat['Runway paint'];steel=mat['Titanium'];bright=mat['Satin alloy'];copper=mat['Brass'];blue=mat['07 | Cold panels'];night=mat['07 | Structural steel'];ice=mat['07 | Running lights']
graphite=surface('Inlaid graphite',(.022,.029,.025,1),.23,.7)
paper=surface('Ivory • high visibility',(.75,.755,.68,1),.22,.51,.14)
# Narrow and widen the stencilled figures separately from the flanking wings.
mark=obj['Flight markings | Runway paint']
mark.data=mark.data.copy()
for v in mark.data.vertices:
 if -3.25<v.co.y<4:
  v.co.x*=1.062;v.co.y=.36+(v.co.y-.36)*.883
 elif v.co.y>=4:v.co.x*=1.045;v.co.y-=.29
 else:v.co.x*=1.108;v.co.y+=.24
# Retain the polar silhouettes. Rebuild the small engraved graticule and laurel as geometry.
for side in (0,180):
 logo=obj['Airlock %d | Runway paint'%side];logo.data=logo.data.copy()
 sign=1 if side==0 else -1
 for v in logo.data.vertices:
  if sign*v.co.x<-.9:
   v.co.x=(-2.025+(v.co.x*sign+2.08)*.598)*sign
   v.co.z=-.923+(v.co.z+.922)*.672
  else:v.co.x*=1.045
 pose(angle=radians(side))
 cx=-2.025*.916;cz=-.923;yy=-10.789
 def pt(a,r,off=0):return (cx+r*cos(a),yy+off,cz+r*sin(a))
 for rr in [.163,.312,.47,.638]:
  for i in range(40):
   rod(pt(i*pi/20,rr),pt((i+1)*pi/20,rr),.012 if rr<.61 else .023,paper,5)
 for j in range(12):
  rod(pt(j*pi/6,.05),pt(j*pi/6,.637),.009,paper,5)
 for q in [-1,1]:
  for j in range(12):
   a=-pi/2+q*(.045+j*.188);a1=a+q*.188
   rod(pt(a,.812),pt(a1,.812),.020,paper,6)
   for k in [-1,1]:
    rod(pt(a,.81),pt(a+q*.115,.812+k*.074),.010,paper,6,.041)
    rod(pt(a+q*.115,.812+k*.074),pt(a+q*.204,.812+k*.125),.041,paper,6,.003)
finish('Polar seal • meridians and wreath',skin,lift)
# Deck expansion joints, countersunk fasteners and pipe ties.
for u in [-1,1]:
 for j in [-1,1]:
  for i in range(13):
   x=u*(.34+i*.423);y=j*7.745
   shaft(x,y,3.891,.034,.014,ink,8)
   shaft(x,y,3.9,.017,.012,steel,6)
  for n in range(3):
   x=u*(4.63+n*.24)
   box(x,j*5.21,3.896,.13,.038,.013,steel)
  for n in range(4):
   y=j*(1.5+n*1.76)
   box(u*5.93,y,3.892,.264,.037,.015,ink)
   for k in [-1,1]:shaft(u*5.93,y+k*.093,3.895,.031,.017,bright,8)
  for x in [7.14,8.58]:
   box(x*u,3.03*j,3.88,.055,5.77,.116,steel)
  for y in [1.67,3.41]:
   box(7.84*u,y*j,4.051,1.522,.071,.06,steel)
   for k in [-1,1]:shaft(7.84*u+k*.671,y*j,4.09,.058,.024,ink,8)
 for j in range(-3,4):box(u*6.153,j*2.18,3.899,.033,2.13,.023,graphite)
 for i in range(28):
  y=-7.28+i*.54
  box(u*6.073,y,3.893,.049,.17,.015,steel if i%7==0 else ink)
for x in [-3.118,0,3.118]:
 for a,b in [(-7.79,-5.96),(-3.79,-2.82),(3.563,4.063),(6.72,7.82)]:
  box(x,(a+b)*.5,3.892,.038,b-a,.019,graphite)
for y in [-3.976,3.976]:
 box(0,y,3.893,8.71,.04,.017,graphite)
finish('Flight deck • locks, witness marks and ties',skin,lift)
# Station central hatch is lit from below. Radial ribs catch the ring light at a low angle.
pale=surface('Inner skin • silver',(.301,.32,.297,1),.55,.48,.21)
gold=surface('Thermal foil • ochre',(.451,.243,.092,1),.74,.48,.13)
shaft(0,0,-163.8,25.96,.35,pale,112)
for i in range(32):
 pose(angle=2*pi*i/32)
 box(15,0,-164.17,19.4,.48,.54,night)
 box(23,0,-164.64,3.68,1.6,.54,blue if i%2 else gold)
 if i%4==0:box(19.6,0,-164.6,1,.17,.32,ice)
pose()
for r1 in (4.3,6.1,11,16.3,20.88,25):
 band(r1,.48,-164.51,.38,night if r1<10 else steel)
shaft(0,0,-164.62,3.91,1.01,blue,48)
finish('Radial pressure hatch',radial,hub)
for k in range(16):
 pose(angle=k*pi/8)
 for j in range(4):
  z=-47-j*27
  box(34,0,z,.46,4.98,25.8,pale if (j+k)%3 else blue)
  for u in [-1,1]:
   rod((34.47,u*2.88,z-13.47),(34.47,u*2.88,z+13.47),.26,night)
   for l in range(4):box(34.47,u*2.88,z-9+l*6,.6,1.1,.48,steel)
  for l in range(3):box(34.45,0,z+7.6+.77*l,.48,3.08,.38,night)
  if (k+2*j)%5==0:box(34.54,0,z-8,.62,1.856,.313,ice)
finish('Axial service covers and radiator slits',radial,spin)

