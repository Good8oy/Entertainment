# Moving launch-girder shadow and frontal bounce.
def fixture(name,xyz,aim,rgb,w,h,values):
 d=bpy.data.lights.new(name,'AREA');d.color=rgb;d.shape='RECTANGLE';d.size=w;d.size_y=h
 o=bpy.data.objects.new(name,d);skin.objects.link(o);o.parent=lift
 o.location=xyz;o.rotation_euler=(Vector(aim)-Vector(xyz)).to_track_quat('-Z','Y').to_euler()
 for f,p in values:key(d,'energy',f,p)
fixture('Shaft • daylight',(-13,-24,13),(0,-9,1),(1,.892,.731),17.5,11,[(1,0),(78,8300),(135,11200),(211,11800),(266,8100),(310,7330),(360,0),(1410,0),(1686,2776),(1778,6860),(1873,1595),(2020,1100),(2120,0)])
fixture('Apron • reflected ignition',(4,-13,-11),(2,-4,0),(1,.36,.123),19,4,[(1,0),(140,0),(153,2940),(182,3880),(244,2830),(301,1800),(472,280),(599,366),(692,643),(780,122),(837,0)])
fixture('Crown • skylight',(-1,0,24),(0,0,3),(.95,.955,.928),18,8,[(1,800),(47,1200),(102,0),(305,900),(412,1630),(522,1800),(581,0),(878,0),(993,1624),(1101,1214),(1256,0)])
# Deck nonskid texture is locked to local coordinates.
for name in ['Deck | basalt','Deck | tiles','Runway paint','07 | Ceramic cladding','07 | Pearl grey enamel','07 | Oxidized trim']:
 tree=mat[name].node_tree;nn=tree.nodes;p=nn.get('Principled BSDF');sock=p.inputs[0]
 if not sock.is_linked:continue
 src=sock.links[0].from_socket
 coord=nn.new('ShaderNodeTexCoord');coord.location=(-1250,-1480)
 noise=nn.new('ShaderNodeTexNoise');noise.location=(-987,-1480)
 deck=name.startswith('Deck')
 noise.inputs['Scale'].default_value=7.5 if deck else 3.55;noise.inputs['Detail'].default_value=3.2
 noise.inputs['Roughness'].default_value=.63
 ramp=nn.new('ShaderNodeMapRange');ramp.location=(-687,-1480)
 for k,val in enumerate([.295,.705,.54 if deck else .77,1.72 if deck else 1.16]):ramp.inputs[k+1].default_value=val
 scale=nn.new('ShaderNodeVectorMath');scale.operation='SCALE';scale.location=(p.location.x-221,p.location.y-402)
 for a,b in [(coord.outputs['Object'],noise.inputs[0]),(noise.outputs[0],ramp.inputs[0]),(src,scale.inputs[0]),(ramp.outputs[0],scale.inputs['Scale']),(scale.outputs[0],sock)]:tree.links.new(a,b)
 if deck:p.inputs['Metallic'].default_value=.19
sun=obj['Key.002'];sun.data.angle=.012
fixture('Diagonal daylight',(-21.04,-14.17,36),(0,0,4),(1,.936,.84),.49,.55,[(1,23000),(37,40000),(91,3450),(121,0),(319,0),(384,33750),(448,42700),(517,2400),(570,0)])
box(-6.95,-6.8,20,4.16,23,.27,steel,.7854)
for xx in [-1.46,-.97,.26,.92]:
 rod((-17.1+xx,-.3,20),(-2.4+xx,-15.0,20),.21 if xx<0 else .104,steel)
for a in range(6):
 x=-17.1+a*2.41;y=-.3-a*2.41
 rod((x-1.46,y,20),(x+.92,y,20),.093,steel)
 rod((x+.92,y,20),(x+1,y-2.41,20),.061,steel)
finish('Sunbreak • upper truss',skin,lift)
for o in skin.objects:
 if o.name.startswith('Sunbreak'):
  o.visible_camera=False;o.visible_glossy=False;o.visible_diffuse=False
  for f,val in [(1,-1.45),(45,1.38),(82,3.2),(123,30),(330,32),(393,4),(435,-2),(478,-24),(561,-43)]:key(o,'location',f,(val,0,0))
  key(o,'hide_render',1,False);key(o,'hide_render',564,True)
# Reduce density at the rim of the launch vapour, leave the core bright.
for n in mat['Vapour | Pressure front'].node_tree.nodes:
 if n.type=='MATH' and abs(n.inputs[1].default_value-.087)<.0001:n.inputs[1].default_value=.057
 if n.type=='MATH' and abs(n.inputs[1].default_value-.68)<.0001:n.inputs[1].default_value=.83
for name in ['Plume | 0','Plume | 1']:
 for n in mat[name].node_tree.nodes:
  if n.type=='MAP_RANGE':
   n.inputs[3].default_value=.08;n.inputs[4].default_value=1.33
  if n.type=='MATH' and abs(n.inputs[1].default_value-2.1)<.001:n.inputs[1].default_value=2.69
# Larger cloud masses are readable from the moving car.
for name in ['Cloud bank | lower','Cloud bank | upper']:
 for n in mat[name].node_tree.nodes:
  if n.type=='TEX_NOISE':
   n.inputs['Scale'].default_value*=.57 if 'lower' in name else .69
   n.inputs['Detail'].default_value-=.65;n.inputs['Roughness'].default_value=.54

