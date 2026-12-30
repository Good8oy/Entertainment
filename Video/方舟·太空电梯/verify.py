"""Delivery checks. Decode both files fully. Check timestamps, luma, source audio and lock timing."""
import numpy as np,json,subprocess as sp,sys
from pathlib import Path
D=Path(__file__).resolve().parent
def sample(path,opts,dtype=np.uint8):
 return np.frombuffer(sp.check_output(['ffmpeg','-v','error','-xerror','-i',str(path),*opts,'-']),dtype=dtype)
def audio(path):return sample(path,['-t','106.208333','-vn','-ac','1','-ar','48000','-f','f32le'],np.float32)
def green(path):
 buf=sp.check_output(['ffmpeg','-v','error','-ss','80','-i',str(path),'-vf','scale=640:360','-frames:v','28','-pix_fmt','rgb24','-f','rawvideo','-'])
 r,g,b=np.frombuffer(buf,np.uint8).reshape(28,360,640,3).astype('f').transpose(3,0,1,2)
 density=((g>153)&(g>r+47)&(g>b+6)).mean((1,2))
 assert density.max()>.002
 return int(np.argmax(density>density.max()*.33))+1921
def qc(path,wav):
 meta=json.loads(sp.check_output(['ffprobe','-v','error','-show_streams','-show_chapters','-of','json',str(path)]))
 v,a=meta['streams'][:2]
 assert (v['width'],v['height'])==((2560,1440) if '1440p' in path.name else (1920,1080)) and v['pix_fmt']=='yuv420p' and v['color_space']=='bt709'
 assert v['r_frame_rate']=='24/1' and v['avg_frame_rate']=='24/1' and int(v['nb_frames'])==2549
 assert a['channels']==2 and a['sample_rate']=='48000' and a['codec_name']=='aac'
 assert len(meta['chapters'])==12 and all(abs(float(t['duration'])-2549/24)<.025 and float(t['start_time'])==0 for t in [a,v])
 print(path.name,v['width'],v['height'],v['nb_frames'],v['duration'],a['duration'],v['bit_rate'],len(meta['chapters']),flush=True)
 x=audio(path)
 assert len(x)>=5097000
 n=min(len(x),len(wav))
 cc=float(np.corrcoef(x[:n],wav[:n])[0,1])
 print('Audio similarity',round(cc,6));assert cc>.97
 # decoded presentation times are measured in the stream timebase
 pts=sp.check_output(['ffprobe','-v','error','-select_streams','v:0','-show_entries','packet=pts','-of','csv=p=0',str(path)])
 ts=np.sort(np.asarray(pts.split(),np.int64))
 assert len(ts)==2549 and ts[0]==0 and np.all(np.diff(ts)==ts[1])
 img=sample(path,['-vf','scale=320:180','-an','-pix_fmt','gray','-fps_mode','passthrough','-f','rawvideo']).reshape(2549,180,320).astype('f')
 avg=img.mean((1,2));delta=np.abs(np.diff(img,axis=0)).mean((1,2))
 print('Black frames',np.where(avg<1)[0]+1,'Repeated',np.where(delta==0)[0]+2)
 assert avg[:2514].min()>1 and avg[-1]<1 and (delta[:2514]>0).all()
 print('Largest changes',[(int(i+2),round(float(delta[i]),3)) for i in np.argsort(-delta)[:10]])
 for f in [263,583,903,1223,1543,1863,2183,2503]:
  print('Batch edge',f,round(float(delta[f-1]),3),'median',round(float(np.median(delta[f-10:f+10])),3))
 print('Lock green',green(path),flush=True)
 assert green(path)==1940
 return img
if __name__=='__main__':
 ref=Path(sys.argv[1]).resolve() if len(sys.argv)>1 else D/'mix.wav'
 wav=audio(ref)
 if ref.suffix.lower()=='.mp4':
  print('Reference green',green(ref))
  assert green(ref)==1940
 A=qc(D/'Cinema_1440p.mp4',wav)
 B=qc(D/'Cinema_1080p.mp4',wav)
 print('Format difference',abs(A-B).mean())
 assert np.abs(A-B).mean()<1.9
 print('Passed',flush=True)

