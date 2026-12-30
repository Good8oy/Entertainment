"""Fit smooth global curves to reference-frame light levels, never transferring image data."""
from pathlib import Path
import time,sys,numpy as np
from reference import profile
D=Path(__file__).parent.resolve()
W,H=2560,1440
def get_profile(path,count):
 # read a stratified set of 2x2 samples on the common aspect ratio
 data=np.memmap(path,'uint8',mode='r',shape=(count,H,W,3))
 samples=np.empty((count,68,128,3),np.uint8)
 for i in range(0,count,24):
  x=data[i:i+24,48:1390:20,10::20,:].astype(np.uint16)
  x+=data[i:i+24,49:1391:20,11::20,:]
  x+=data[i:i+24,49:1391:20,10::20,:]
  x+=data[i:i+24,48:1390:20,11::20,:]
  samples[i:i+24]=(x+2)//4
 return profile(samples)
def smooth(x,n):
 pad=np.pad(x,((n,n),(0,0)),mode='edge')
 k=np.hanning(2*n+1);k/=k.sum()
 return sum(w*pad[i:i+len(x)] for i,w in enumerate(k))
def fit(src,dst):
 N=len(src);t=np.arange(N)/24.
 table=np.zeros((N,259),np.float32)
 # Conservative low-frequency matching; retain local contrast and keep rims from clipping.
 for i,(s,g) in enumerate(zip(src,dst)):
  u=np.arange(256); delta=np.zeros_like(u,dtype=float);total=np.ones_like(delta)*.37
  for a,b,w in zip(s[:5],g[:5],[1,.87,.98,.91,.37]):
   weight=w*np.exp(-.5*((u-a)/41)**2)
   delta+=weight*np.clip(b-a,-27,27)
   total+=weight
  delta=.57*delta/total+.21*np.clip(g[8]-s[8],-21,21)
  delta*=np.minimum(1,u/32)*np.minimum(1,(255-u)/53)
  table[i,:256]=delta
  table[i,256:]=np.clip((g[5:8]-s[5:8])*.78,-7,7)
 gain=np.clip((99.6-t)/2,0,1)
 return (smooth(table,19)*gain[:,None]).astype('<f4')
def run(path,count):
 goal=np.fromfile(D/'photometry.bin','<f4').reshape(2549,9)[:count]
 src=get_profile(path,count)
 tab=fit(src,goal)
 print('Tone lift',tab.min(),tab.max(),'at middle grey',tab[:,110].mean(),flush=True)
 np.savetxt(D/'curves.csv',np.c_[np.arange(1,count+1),src[:,8],goal[:,8],tab[:,32],tab[:,110],tab[:,190]],fmt='%.4f',delimiter=',',header='frame,render_luma,reference_luma,shadows,midtones,highlights')
 tab.tofile(D/'curves.bin')
if __name__=='__main__':run(D/'Master.rgb',2549)

