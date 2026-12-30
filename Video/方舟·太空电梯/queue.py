"""Render resumable batches, verifying frame header, dimensions and IEND before releasing each batch."""
from pathlib import Path
import subprocess as sp,sys,struct,time
D=Path(__file__).resolve().parent
B=sys.argv[1] if len(sys.argv)>1 else 'blender'
def valid(i):
 p=D/'frames'/('%04d.png'%i)
 if not p.exists() or p.stat().st_size<11059200:return False
 with p.open('rb') as f:
  f.seek(16);wh=struct.unpack('>II',f.read(8));f.seek(-8,2)
  return wh==(2560,1440) and f.read(4)==b'IEND'
def render():
 (D/'frames').mkdir(exist_ok=True)
 k=1;fail=0
 while k<=2549:
  if valid(k):k+=1;continue
  j=k
  while j<min(2549,k+319) and not valid(j+1):j+=1
  with (D/f'render_{k}.log').open('wb') as log:
   code=sp.call([B,'-b','Cinema.blend','--python-exit-code','1','-P','gpu.py','-s',str(k),'-e',str(j),'-a'],stdout=log,stderr=sp.STDOUT,cwd=D)
  fail=0 if valid(k) else fail+1
  if fail>=2:raise RuntimeError((k,code))
  print('Pass',k,j,code,flush=True)
 print('Verified PNG 1–2549',flush=True)
if __name__=='__main__':render()
