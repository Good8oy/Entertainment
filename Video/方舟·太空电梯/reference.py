from pathlib import Path
import sys,numpy as np,subprocess as sp
D=Path(__file__).resolve().parent
def sample(path,crop):
 vf=('crop=1920:1012,' if crop else '')+'scale=128:68:flags=area,format=rgb24'
 raw=sp.check_output(['ffmpeg','-v','error','-i',str(path),'-an','-vf',vf,'-f','rawvideo','-'])
 return np.frombuffer(raw,np.uint8).reshape(2549,68,128,3)
def profile(xx):
 # Use photometric data alone. Exclude the upper corner and fade to title.
 x=xx[:,4:66,3:125].astype('f4')
 y=.25*x[:,:,:,0]+.625*x[:,:,:,1]+.125*x[:,:,:,2]
 qs=np.percentile(y,[3,20,55,90,98],axis=(1,2)).T
 signal=np.clip((y-14)*.022,0,1)*np.clip((243-y)*.024,0,1)
 chroma=((x-y[:,:,:,None])*signal[:,:,:,None]).mean((1,2))/(signal.mean((1,2))[:,None]+.001)
 t=np.column_stack([qs,chroma,y.mean((1,2))])
 pad=np.pad(t,((12,12),(0,0)),mode='edge')
 kernel=np.hanning(25);kernel/=kernel.sum()
 return sum(kernel[i]*pad[i:i+len(t)] for i in range(25))
if __name__=='__main__':
 goal=profile(sample(sys.argv[1],False))
 goal.astype('<f4').tofile(D/'photometry.bin')
 if len(sys.argv)>2:
  prev=profile(sample(sys.argv[2],True))
  for i in [37,104,167,235,340,435,522,640,706,765,815,913,1049,1156,1320,1500,1640,1770,1885,1943,2040,2160,2240,2350,2430]:
   print(i,'ref',np.rint(goal[i-1]).astype(int),'old',np.rint(prev[i-1]).astype(int))

