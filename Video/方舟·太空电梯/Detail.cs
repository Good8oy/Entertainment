using System;
using System.IO;
using System.Threading.Tasks;
class Detail {
 const int W=2560,H=1440,N=W*H,B=N*3;
 static byte[] src=new byte[B],dst=new byte[B];
 static int[] y=new int[N];
 static float[] lut=new float[259];
 static byte Clip(float a) {return a<0? (byte)0 : a>255?(byte)255:(byte)(a+.5f);}
 static void Transform() {
  Parallel.For(0,H,j=>{
   for(int n=j*W,e=n+W;n<e;n++){
    int k=n*3;y[n]=(src[k]*54+src[k+1]*183+src[k+2]*19+128)>>8;
   }
  });
  Parallel.For(0,H,j=>{
   int a=j>0?-W:0,b=j<H-1?W:0;
   for(int x=0,n=j*W;x<W;x++,n++){
    int L=y[n],l=x>0?-1:0,r=x<W-1?1:0;
    int ll=y[n+l],rr=y[n+r],up=y[n+a],dn=y[n+b];
    int lo=Math.Min(Math.Min(ll,rr),Math.Min(up,dn)),hi=Math.Max(Math.Max(ll,rr),Math.Max(up,dn));
    float diff=L-(2*(ll+rr+up+dn)+y[n+a+l]+y[n+a+r]+y[n+b+l]+y[n+b+r])*(1f/12f);
    float strength=Math.Min(1,Math.Abs(diff)*.333f)*Math.Min(1,(hi-lo)*.09f);
    float edge=Math.Min(9f,Math.Max(-9f,diff*.46f*strength));
    edge=edge>0?Math.Min(edge,Math.Max(0,hi-L)*.43f+1.45f):Math.Max(edge,-Math.Max(0,L-lo)*.43f-1.45f);
    float gain=Math.Min(1,Math.Min(L*.023f,(255-L)*.019f)),v=lut[L]+edge;
    int k=3*n;
    dst[k]=Clip(src[k]+v+lut[256]*gain);
    dst[k+1]=Clip(src[k+1]+v+lut[257]*gain);
    dst[k+2]=Clip(src[k+2]+v+lut[258]*gain);
   }
  });
 }
 static void Main(string[] args){
  int count=int.Parse(args[0]);
  using(var input=new FileStream("Master.rgb",FileMode.Open,FileAccess.Read,FileShare.ReadWrite,262144,FileOptions.SequentialScan))
  using(var data=new BinaryReader(File.OpenRead("curves.bin"))){
   var output=Console.OpenStandardOutput();
   for(int f=0;f<count;f++){
    int k=0;while(k<B){int len=input.Read(src,k,B-k);if(len<=0)throw new EndOfStreamException();k+=len;}
    Buffer.BlockCopy(data.ReadBytes(259*4),0,lut,0,259*4);
    Transform();output.Write(dst,0,B);if(f%200==0)Console.Error.WriteLine("Encoded input frame "+(f+1));
   }
  }
 }
}
