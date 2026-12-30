from trace import *
from multiprocessing import Pool
def extract(limits):
 a,b=limits
 v=cv.VideoCapture(src);v.set(cv.CAP_PROP_POS_FRAMES,a)
 for f in range(a,b):
  ok,img=v.read();assert ok
  dst=out/('%04d.opv'%f)
  if dst.exists():continue
  d=trace(img);tmp=dst.with_suffix('.tmp');tmp.write_bytes(d);tmp.replace(dst)
 v.release()
 return (a,b)
if __name__=='__main__':
 with Pool(6) as workers:
  for r in workers.imap_unordered(extract,[(i,min(i+24,973)) for i in [48,72,96,120,144,168,192,0,24,*range(216,973,24)]]):print(r,flush=True)

