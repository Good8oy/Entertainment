import bpy
dev=bpy.context.preferences.addons['cycles'].preferences
dev.compute_device_type='OPTIX';dev.get_devices()
for x in dev.devices:x.use=x.type=='OPTIX'
print('GPU',[(x.name,x.use) for x in dev.devices],flush=True)
