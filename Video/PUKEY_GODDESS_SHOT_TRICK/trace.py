import sys,os,time,zlib,struct
from pathlib import Path
sys.path.insert(0,'lib')
import cv2 as cv,numpy as np
cv.setNumThreads(1)
src='../Opening/T_PRERENDER_OP_SC.mp4'
W,H=1920,1080
out=Path('paths');out.mkdir(exist_ok=True)
lev=[[0,3,7,11,15,20,26,32,39,47,56,66,77,88,100,112,124,136,148,160,172,184,196,208,219,229,239,248,255],
[0,20,36,51,65,79,91,102,112,119,124,128,132,137,144,153,163,174,186,198,210,222,234,246,255],
[0,15,30,45,60,74,86,97,107,115,121,125,128,131,135,142,151,162,175,188,201,214,228,241,255]]
lev=[list(range(0,36,3))+list(range(36,255,6))+[255],*([list(range(0,96,8))+list(range(96,164,4))+list(range(164,255,7))+[255]]*2)]
def get(frame):
 cap=cv.VideoCapture(src);cap.set(cv.CAP_PROP_POS_FRAMES,frame);ok,im=cap.read();cap.release();assert ok;return im
def trace(im):
 y,cr,cb=cv.split(cv.cvtColor(im,cv.COLOR_BGR2YCrCb))
 luma=cv.GaussianBlur(y,(5,5),.72)
 flat=cv.GaussianBlur(luma,(9,9),2.5)
 cv.copyTo(flat,cv.compare(cv.absdiff(flat,luma),4,cv.CMP_LT),luma)
 planes=[luma]+[cv.GaussianBlur(cv.resize(i,(960,540),interpolation=cv.INTER_AREA),(3,3),.62) for i in [cr,cb]]
 buf=bytearray(b'OPV1')
 for index,(ch,pal) in enumerate(zip(planes,lev)):
  for l,v in zip(pal,pal[1:]):
   mask=cv.threshold(ch,(l+v)//2,255,cv.THRESH_BINARY)[1]
   contours=cv.findContours(mask,cv.RETR_LIST,cv.CHAIN_APPROX_SIMPLE)[0]
   paths=[cv.approxPolyDP(a,.63 if not index else .58,True) for a in contours if len(a)>=4 and cv.contourArea(a)>= (2 if not index else 1.5)]
   paths=[p for p in paths if len(p)>=3]
   if not paths:continue
   pts=np.concatenate(paths).reshape(-1,2).astype('<i2')
   pts[1:]=np.diff(pts,axis=0)
   buf+=struct.pack('<BBI',index,v,len(paths))
   buf+=np.fromiter(map(len,paths),dtype='<i4').tobytes()
   buf+=pts.tobytes()
 return zlib.compress(buf,2)
def unpack(data):
 buf=zlib.decompress(data);assert buf[:4]==b'OPV1'
 p=4
 while p<len(buf):
  ix,value,k=struct.unpack_from('<BBI',buf,p);p+=6
  lens=np.frombuffer(buf,dtype='<i4',count=k,offset=p).cumsum();p+=4*k
  n=int(lens[-1])
  xy=np.frombuffer(buf,dtype='<i2',count=n*2,offset=p).reshape(-1,2).cumsum(axis=0,dtype=np.int32);p+=4*n
  yield ix,value,xy,lens
def draw(data):
 planes=[np.zeros((H,W),np.uint8)]+[np.zeros((540,960),np.uint8) for _ in range(2)]
 for ix,v,xy,lens in unpack(data):
  polys=[xy[i:j] for i,j in zip([0,*lens[:-1]],lens)]
  cv.fillPoly(planes[ix],polys,v,lineType=cv.LINE_8)
 y=planes[0];y=cv.addWeighted(y,1.49,cv.GaussianBlur(y,(5,5),1.2),-.49,0)
 return cv.cvtColor(cv.merge([y]+[cv.resize(pl,(W,H),interpolation=cv.INTER_CUBIC) for pl in planes[1:]]),cv.COLOR_YCrCb2BGR)
if __name__=='__main__':
 for f in map(int,sys.argv[1:]):
  im=get(f);a=time.time();d=trace(im);b=time.time();res=draw(d);c=time.time()
  print(f,len(d),round(b-a,3),round(c-b,3),cv.PSNR(im,res),flush=True)
  cv.imwrite('test%d.png'%f,cv.resize(res,(960,540),interpolation=cv.INTER_AREA))
  cv.imwrite('sample%d.png'%f,res)

