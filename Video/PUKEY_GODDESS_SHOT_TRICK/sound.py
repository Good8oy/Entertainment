"""Analyse the mixed reference as short overlapping banks of sinusoids, then synthesise the strongest partials."""
import sys,wave,numpy as np
N=2048;hop=384;samples=973*2000
window=np.hanning(N).astype('f')
count=len(range(0,samples+N//2,hop))
def analyse():
 x=np.fromfile('reference.f32','<f4').reshape(-1,2)[:samples]
 x=np.pad(x,((N//2,N),(0,0)))
 # Mid and side analysis; retain peaks and their neighbouring bins, no PCM in the parameter file
 A=np.zeros((count,2,N//2+1),np.uint8);P=np.zeros_like(A)
 for j in range(count):
  a=x[j*hop:j*hop+N];a=np.stack(((a[:,0]+a[:,1])*.5,(a[:,0]-a[:,1])*.5))
  z=np.fft.rfft(a*window)
  mag=np.abs(z)
  pk=(mag>=np.roll(mag,1,axis=-1)) & (mag>=np.roll(mag,-1,axis=-1))
  pk[:,0]=False;pk[:,795:]=False
  # soften the high-frequency cut and keep quieter treble transients
  weight=mag*pk*np.minimum(4,np.sqrt(1+np.arange(N//2+1)/36))
  cutoff=np.partition(weight,-96,axis=-1)[:,[-96]]
  sel=pk & (weight>=cutoff)
  mask=sel|np.roll(sel,1,axis=-1)|np.roll(sel,-1,axis=-1)
  A[j]=np.where(mask,np.rint(np.clip(141+11*np.log2(np.maximum(mag,1e-8)),0,255)),0)
  P[j]=np.where(mask,np.round(np.angle(z)*(128/np.pi))%256,0)
 np.savez_compressed('partials.npz',level=A,phase=P)
def synthesise():
 params=np.load('partials.npz')
 A,P=params['level'],params['phase']
 audio=np.zeros((samples+2*N,2));norm=np.zeros(samples+2*N)
 for j in range(count):
  level=A[j].astype('f')
  bank=np.where(level>0,2**((level-141)/11),0)*np.exp(1j*P[j]*(np.pi/128))
  mid,side=np.fft.irfft(bank)*window
  sl=slice(j*hop,j*hop+N)
  audio[sl,0]+=mid+side;audio[sl,1]+=mid-side;norm[sl]+=window**2
 sl=slice(N//2,N//2+samples)
 audio=audio[sl]/norm[sl,None]
 audio*=min(.52,.81/np.max(np.abs(audio)))
 audio[:96]*=np.linspace(0,1,96)[:,None];audio[-240:]*=np.linspace(1,0,240)[:,None]
 with wave.open('SC_Resynth.wav','wb') as w:
  w.setparams((2,2,48000,0,'NONE','NONE'));w.writeframes(np.rint(audio*32767).astype('<i2').tobytes())
if __name__=='__main__':
 if '--analyse' in sys.argv:analyse()
 synthesise()

