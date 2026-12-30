import subprocess as sp,sys
ff=sys.argv[1] if len(sys.argv)>1 else 'ffmpeg'
sp.run([ff,'-loglevel','error','-y','-i','SC_Redrawn_Silent.mp4','-i','SC_Resynth.wav','-c:v','copy','-af','volume=-1.5dB','-c:a','aac','-b:a','320k','-movflags','+faststart','-metadata','title=PUKEY GODDESS SHOT TRICK · 简体中文开场轮廓重绘','SC_Redrawn.mp4'],check=True)

