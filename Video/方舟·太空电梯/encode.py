"""Finish at 1440p and derive the 1080p viewing copy from the same RGB input."""
import os,subprocess as sp,sys
from pathlib import Path
from tone import run
D=Path(__file__).resolve().parent
def chapters():
 beats=[(0,'发射井'),(6,'点火升空'),(14,'海上基地'),(24,'穿越云层'),(35,'高空回望'),(43,'地球弧光'),(54,'轨道制动'),(63,'接近主环'),(71.25,'第七环泊位'),(82,'飞越空间站'),(93,'方舟全景'),(98.5,'片尾')]
 rows=[';FFMETADATA1','title=方舟 • SEV-02']
 for i,(t,title) in enumerate(beats):
  end=round(beats[i+1][0]*24) if i+1<len(beats) else 2549
  rows+=['[CHAPTER]','TIMEBASE=1/24','START='+str(round(t*24)),'END='+str(end),'title='+title]
 (D/'chapters.txt').write_text('\n'.join(rows)+'\n',encoding='utf8')
def finish(n):
 preview=n!=2549
 src=D/'Master.rgb'
 assert src.stat().st_size>=n*2560*1440*3
 if not preview:assert src.stat().st_size==n*2560*1440*3
 run(src,n)
 chapters()
 exe=D/'Detail.exe'
 sp.run([os.environ['SystemRoot']+'/Microsoft.NET/Framework64/v4.0.30319/csc.exe','/nologo','/platform:x64','/optimize+','/out:Detail.exe','Detail.cs'],cwd=D,check=True)
 t=str(n/24)
 opts=['-map_chapters','3','-map_metadata','3','-c:v','libx264','-preset','fast','-crf','13','-threads:v','6','-pix_fmt','yuv420p','-colorspace','bt709','-color_primaries','bt709','-color_trc','bt709','-g','72','-force_key_frames','chapters','-x264-params','aq-mode=3:aq-strength=0.79:deblock=-1,-1','-c:a','aac','-b:a','256k','-ar','48000','-movflags','+faststart']
 graph=("[0:v]format=gbrp[plate];"
 "[2:v]scale=960:708:flags=lanczos,pad=2560:1440:1532:276:color=black,format=gbrp,fade=t=in:s=2363:n=33[card];"
 "[plate][card]blend=all_mode=screen:shortest=1:enable='gte(n,2363)',fade=t=out:s=2514:n=34,split[big][small];"
 "[big]scale=out_color_matrix=bt709:flags=accurate_rnd+full_chroma_int,format=yuv420p,setsar=1[master];"
 "[small]scale=1920:1080:out_color_matrix=bt709:flags=lanczos+accurate_rnd+full_chroma_int,format=yuv420p,unsharp=5:5:0.23:3:3:0,setsar=1[hd]")
 prefix=('Trial_'+str(n) if preview else 'Cinema')
 cmd=['ffmpeg','-v','error','-nostdin','-y','-f','rawvideo','-pixel_format','rgb24','-video_size','2560x1440','-framerate','24','-i','pipe:0','-i','mix.wav','-framerate','24','-loop','1','-t',t,'-i','Title.png','-f','ffmetadata','-i','chapters.txt','-filter_complex_threads','4','-filter_complex',graph,
 '-map','[master]','-map','1:a','-t',t,*opts,prefix+'_1440p.mp4',
 '-map','[hd]','-map','1:a','-t',t,*opts,prefix+'_1080p.mp4']
 p=sp.Popen([exe,str(n)],cwd=D,stdout=sp.PIPE)
 q=sp.Popen(cmd,cwd=D,stdin=p.stdout)
 p.stdout.close();result=q.wait();rc=p.wait()
 assert result==0 and rc==0
 print('Encoded',prefix,n)
if __name__=='__main__':finish(int(sys.argv[1]) if len(sys.argv)>1 else 2549)
