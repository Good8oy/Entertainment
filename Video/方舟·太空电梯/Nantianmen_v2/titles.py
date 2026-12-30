from pathlib import Path
import subprocess as sp,sys,os,json
D=Path(__file__).resolve().parent
os.chdir(D)
off=2364
n=2549-off
src=D/'Master.rgb'
if not src.exists() or src.stat().st_size!=n*2560*1440*3:
 sp.run([sys.executable,'../process.py','--start',str(off+1),'--end','2549','--output',str(src)],check=True)
Path('curves.bin').write_bytes(Path('../curves.bin').read_bytes()[off*259*4:])
F=['ffmpeg','-nostdin','-v','error','-y']
opts='-c:v libx264 -preset fast -crf 13 -threads:v 6 -pix_fmt yuv420p -colorspace bt709 -color_primaries bt709 -color_trc bt709 -g 72 -x264-params aq-mode=3:aq-strength=0.79:deblock=-1,-1'.split()
graph=("[0:v]format=gbrp[plate];"
"[1:v]scale=960:708:flags=lanczos,pad=2560:1440:1532:276:color=black,format=gbrp,"
r"drawtext=fontfile='C\:/Windows/Fonts/STZHONGS.TTF':text='南天门计划·中国':fontsize=80:fontcolor=white:x=1996-text_w/2:y=1012,"
"fade=t=in:s=0:n=33,trim=start_frame=1,setpts=PTS-STARTPTS[card];"
"[plate][card]blend=all_mode=screen:shortest=1,fade=t=out:s=150:n=34[big];"
"[big]scale=out_color_matrix=bt709:flags=accurate_rnd+full_chroma_int,format=yuv420p,setsar=1[master]"
)
cmd=F+'-f rawvideo -pixel_format rgb24 -video_size 2560x1440 -framerate 24 -i pipe:0 -framerate 24 -loop 1 -t 8 -i ../Title.png -filter_complex_threads 4 -filter_complex'.split()+[graph,'-map','[master]',*opts,'tail_1440p.mp4']
p=sp.Popen(['../Detail.exe',str(n)],stdout=sp.PIPE)
q=sp.Popen(cmd,stdin=p.stdout)
p.stdout.close()
assert q.wait()==0 and p.wait()==0
def probe(name):
 return json.loads(sp.check_output(['ffprobe','-v','error','-show_streams','-show_chapters','-show_data_hash','sha256','-of','json',name],encoding='utf8'))
for res in ['1440p']:
 name='Nantianmen_v2_'+res+'.mp4'
 if not Path(name).is_file():
  name=str(D.parent.parent/'01_成片'/name)
 head='head_'+res+'.mp4'
 tail='tail_'+res+'.mp4'
 out='Revised_'+res+'.mp4'
 v=probe(tail)['streams'][0]
 ref=probe(name)
 print(res,v['nb_frames'],v['duration'],flush=True)
 assert int(v['nb_frames'])==n
 sp.run(F+['-i',name,'-map','0:v:0','-frames:v',str(off),'-map_chapters','-1','-an','-c:v','copy',head],check=True)
 same=probe(head)['streams'][0]['extradata_hash']==v['extradata_hash']
 print('identical SPS/PPS',same,flush=True)
 Path('join.txt').write_text(f"file '{head}'\nduration 98.500000\nfile '{tail}'\n",encoding='ascii')
 sp.run(F+['-f','concat','-auto_convert',str(int(not same)),'-i','join.txt','-i',name,'-map','0:v:0','-map','1:a:0','-map_metadata','1','-map_chapters','1','-c','copy','-movflags','+faststart',out],check=True)
 new=probe(out)
 chapters=lambda x:[(i['start_time'],i['end_time'],i['tags']['title']) for i in x['chapters']]
 assert chapters(new)==chapters(ref)
 for key in ['nb_frames','width','height','avg_frame_rate','duration','start_time']:
  assert ref['streams'][0][key]==new['streams'][0][key],key
 print(out,'checked',len(new['chapters']),'chapters',new['streams'][0]['nb_frames'],'frames',flush=True)





