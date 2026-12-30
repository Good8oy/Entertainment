"""Apply shot grades from lossless Blender frames. No spatial resizing or temporal filters."""
from pathlib import Path
import argparse,subprocess as sp,os,sys,time,shutil
D=Path(__file__).resolve().parent
F=['ffmpeg','-hide_banner','-nostdin','-loglevel','error','-y']
SIZE=2560*1440*3
def compile_pass():
 exe=D/'Optics.exe'
 if not exe.exists() or exe.stat().st_mtime<(D/'Optics.cs').stat().st_mtime:
  sp.run([os.environ['SystemRoot']+'/Microsoft.NET/Framework64/v4.0.30319/csc.exe','/nologo','/platform:x64','/optimize+','/out:Optics.exe','Optics.cs'],cwd=D,check=True)
 return exe
def compose(path,a,b,dst):
 exe=compile_pass()
 p=sp.Popen(F+['-threads','3','-framerate','24','-start_number',str(a),'-i',str(path/'%04d.png'),'-frames:v',str(b-a+1),'-pix_fmt','rgb24','-f','rawvideo','-'],stdout=sp.PIPE)
 q=sp.Popen([exe,str(a),str(b)],cwd=D,stdin=p.stdout,stdout=dst)
 p.stdout.close()
 err=q.wait()
 assert p.wait()==0 and err==0
def run(opt):
 path=opt.frames.resolve();target=opt.output.resolve()
 start=opt.start
 if opt.resume and target.exists():
  start+=target.stat().st_size//SIZE
 assert opt.end<=2549 and start<=opt.end+1 and opt.start>0
 with open(target,'r+b' if opt.resume and target.exists() else 'wb') as dst:
  dst.seek((start-opt.start)*SIZE)
  for a in range(start,opt.end+1,48):
   b=min(opt.end,a+47)
   ticks=0
   while not all((path/f'{n:04}.png').is_file() and (path/f'{n:04}.png').stat().st_size>11059200 for n in range(a,b+1)):
    if not opt.watch or ticks>800:raise RuntimeError(f'Frames {a}–{b} incomplete')
    time.sleep(8);ticks+=1
   if opt.watch:time.sleep(1)
   compose(path,a,b,dst)
   dst.flush()
   assert dst.tell()==(b-opt.start+1)*SIZE
   print('Graded',a,b,flush=True)
  dst.truncate()
 assert target.stat().st_size==(opt.end-opt.start+1)*SIZE
if __name__=='__main__':
 p=argparse.ArgumentParser()
 p.add_argument('--start',type=int,default=1);p.add_argument('--end',type=int,default=2549)
 p.add_argument('--resume',action='store_true');p.add_argument('--watch',action='store_true')
 p.add_argument('--frames',type=Path,default=D/'frames')
 p.add_argument('--output',type=Path,default=D/'Master.rgb')
 run(p.parse_args())

