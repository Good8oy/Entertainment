from pathlib import Path
import hashlib,os,subprocess as sp
os.chdir(Path(__file__).resolve().parent)
original={
 '1080p':'b383bbb157990ed771a77f23e40f913c9f75fd348d63092af8e5741c24bb8295',
 '1440p':'def08451ec52b48c4c9645cea7e8758242a84605aac766f99c04e565172de89d',
}
for res in ['1440p']:
 src='Nantianmen_v2_'+res+'.mp4'
 if not Path(src).is_file():
  src=str(Path.cwd().parent.parent/'01_成片'/src)
 with open(src,'rb') as f:
  h=hashlib.sha256()
  for chunk in iter(lambda:f.read(1048576),b''): h.update(chunk)
  if h.hexdigest()!=original[res]: raise ValueError('Changed master: '+src)
 print(src,'sha256 match',flush=True)
 out='Revised_'+res+'.mp4'
 if not Path(out).exists(): out=src
 for params in (['-map 0:a:0','-map 0:v:0 -frames:v 2364'] if src!=out else []):
  def digest(f):
   return sp.check_output(['ffmpeg','-v','error','-i',f,*params.split(),'-c','copy','-f','hash','-hash','sha256','-'])
  assert digest(src)==digest(out)
  print(res,params,'sha256 match',flush=True)
 sp.run(['ffmpeg','-v','error','-xerror','-i',out,'-map','0:v:0','-map','0:a:0','-f','null','-'],check=True)
 print(res,'decode passed',flush=True)


