import subprocess,sys,time
from trace import *
def render(ff):
 p=subprocess.Popen([ff,'-v','error','-y','-f','rawvideo','-pix_fmt','bgr24','-s','1920x1080','-r','24','-i','pipe:0','-vf','noise=alls=3:allf=t+u:all_seed=3088,scale=out_color_matrix=bt709,format=yuv420p','-colorspace','bt709','-color_primaries','bt709','-color_trc','bt709','-c:v','libx264','-threads','6','-preset','fast','-crf','13','-movflags','+faststart','SC_Redrawn_Silent.mp4'],stdin=subprocess.PIPE)
 for f in range(973):
  file=out/('%04d.opv'%f)
  for i in range(240):
   if file.exists():break
   time.sleep(.5)
  frame=draw(file.read_bytes());p.stdin.write(frame.tobytes())
  if f%100==0:print(f,flush=True)
 p.stdin.close()
 assert p.wait()==0
if __name__=='__main__':render(sys.argv[1] if len(sys.argv)>1 else 'ffmpeg')

