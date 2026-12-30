using System;
using System.IO;
using System.Threading.Tasks;
using System.Runtime.CompilerServices;
// 24 fps, full aperture 2560 x 1440. Projected lift matte at half linear resolution.
class Optics {
 const int W=1280,H=720,N=W*H;
 static float[] xyz,px,py,rails,lights,cam;
 static int[] ix;
 static float[] mint=new float[N],amber=new float[N],cab=new float[N],fine=new float[N], m=new float[N], glow=new float[N], wide=new float[N], fog=new float[N], tmp=new float[N];
 static byte[] buf=new byte[N*12];
 static float[] Read(BinaryReader f,int n) {float[] a=new float[n];Buffer.BlockCopy(f.ReadBytes(4*n),0,a,0,n*4);return a;}
 static void Load() {
  using(var f=new BinaryReader(File.OpenRead("camera.bin"))){
   int nv=f.ReadInt32(),nt=f.ReadInt32(),nr=f.ReadInt32(),nl=f.ReadInt32();
   xyz=Read(f,nv*3);px=new float[nv];py=new float[nv];
   ix=new int[nt*3];Buffer.BlockCopy(f.ReadBytes(nt*12),0,ix,0,nt*12);
   rails=Read(f,nr*4);lights=Read(f,nl*3);cam=Read(f,2549*13);
  }
 }
 static float At(int i,float x,float y,float z) {return cam[i]*x+cam[i+1]*y+cam[i+2]*z+cam[i+3];}
 static float Clamp(float x){return x<=0?0:x>=1?1:x;}
 static float S(float x){x=Clamp(x);return x*x*(3-2*x);}
 static float Ramp(float t,float x,float y){return S((t-x)/(y-x));}
 static float Gate(float t,float a,float b,float c,float d){return Ramp(t,a,b)*Ramp(t,d,c);}
 static byte Byte(float x){return x>=255?(byte)255:x<=0?(byte)0:(byte)(x+.5f);}
 static void Blur(float[] a,int r) {
  int dia=2*r+1;float inv=1f/dia;
  for(int j=0;j<N;j+=W){
   float v=a[j]*(r+1);for(int i=1;i<=r;i++)v+=a[j+i];
   for(int i=0;i<W;i++) {tmp[j+i]=v*inv;v+=a[j+(i+r+1>=W?W-1:i+r+1)]-a[j+(i-r<0?0:i-r)];}
  }
  for(int x=0;x<W;x++){
   float v=tmp[x]*(r+1);for(int i=1;i<=r;i++)v+=tmp[x+i*W];
   for(int i=0;i<H;i++) {a[x+i*W]=v*inv;v+=tmp[x+(i+r+1>=H?H-1:i+r+1)*W]-tmp[x+(i-r<0?0:i-r)*W];}
  }
 }
 static void Tri(int i,int j,int k) {
  float a=px[i],b=px[j],c=px[k],u=py[i],v=py[j],w=py[k],sw;
  if(u>v){sw=u;u=v;v=sw;sw=a;a=b;b=sw;}
  if(v>w){sw=w;w=v;v=sw;sw=c;c=b;b=sw;}
  if(u>v){sw=u;u=v;v=sw;sw=a;a=b;b=sw;}
  int min=Math.Max(0,(int)(u+.5f)),max=Math.Min(H,(int)(w+.5f));if(max<=min)return;
  float s0=(c-a)/(w-u),s1=(b-a)/(v-u),s2=(c-b)/(w-v);
  for(int y=min;y<max;y++){
   float t=y+.5f;int l=(int)(a+(t-u)*s0+.5f),r=(int)((t<v?a+(t-u)*s1:b+(t-v)*s2)+.5f);
   if(l>r){int h=l;l=r;r=h;}l=Math.Max(l,0);r=Math.Min(r,W);
   for(int x=l;x<r;x++)m[y*W+x]=1;
  }
 }
 static void Project(int f,float sec) {
  int h=(f-1)*13;
  Array.Clear(cab,0,N);Array.Clear(m,0,N);Array.Clear(fog,0,N);
  if(sec>78)return;
  for(int n=0;n<px.Length;n++){
   int i=n*3;float a=xyz[i],b=xyz[i+1],c=xyz[i+2],z=.5f/At(h+8,a,b,c);
   px[n]=640+At(h,a,b,c)*z;py[n]=360f+At(h+4,a,b,c)*z;
  }
  for(int i=0;i<ix.Length;i+=3)Tri(ix[i],ix[i+1],ix[i+2]);
  Array.Copy(m,cab,N);Blur(cab,1);
  // Intersect the projection of each parallel rail with each scan line.
  for(int i=0;i<rails.Length;i+=4) {
   float x=rails[i],y=rails[i+1],r=rails[i+3],a=At(h,x,y,0),b=At(h+4,x,y,0),c=At(h+8,x,y,0);
   for(int j=0;j<H;j++){
    float v=j*2-719, z=(b-v*c)/(v*cam[h+10]-cam[h+6]),d=c+z*cam[h+10];
    if(d<=.01f)continue;
    float mid=640+.5f*(a+z*cam[h+2])/d,half=.41f*cam[h+12]*r/d+.1f;
    int l=Math.Max(0,(int)(mid-half)),end=Math.Min(W,(int)(mid+half+1));
    if(half>180)continue;for(int u=l;u<end;u++)m[j*W+u]=1;
   }
  }
  Blur(m,1);
  float strength=Gate(sec,6.03f,6.36f,31.7f,35.32f)+Gate(sec,54.3f,55.75f,70.2f,71.25f);
  if(strength<=0)return;
  for(int i=0;i<lights.Length;i+=3){
   float x=lights[i],y=lights[i+1],z=lights[i+2];
   for(int j=0;j<9;j++) {
    float u=j*1.87f,d=At(h+8,x,y,z-u);
    if(d<2)continue;
    float X=640+At(h,x,y,z-u)*.5f/d,Y=360f+At(h+4,x,y,z-u)*.5f/d;
    float w=cam[h+12]*(1.26f+.104f*j)/d;
    w=Math.Min(144,w);float inv=1/(w*w);
    for(int yy=Math.Max(0,(int)(Y-w));yy<=Math.Min(H-1,(int)(Y+w));yy++)
     for(int xx=Math.Max(0,(int)(X-w));xx<=Math.Min(W-1,(int)(X+w));xx++){
      float e=1-((xx-X)*(xx-X)+(yy-Y)*(yy-Y))*inv;
      if(e>0)fog[yy*W+xx]+=strength*(1-j*.095f)*e*e*e*.198f;
     }
   }
  }
 }
 static void Filter(int f){
  float t=(f-1)/24f;
  float start=Gate(t,-2,-1,2.1f,4.5f), orbitBlue=Gate(t,40.3f,43.67f,48,51.6f);
  float fogLift=Gate(t,4.0f,6.7f,10.5f,14.2f),sunlit=Gate(t,59.0f,62.2f,67.1f,70.3f);
  float transit=Gate(t,23.2f,27.45f,33.72f,37.32f);
  float stationFar=Gate(t,84,87,97.7f,100.7f);
  float wellDark=Gate(t,1.2f,4.1f,6.8f,11.4f);
  float fireFade=Gate(t,5.97f,6.96f,11.1f,14f);
  Project(f,t);
  float lift=Gate(t,2,4.1f,10.3f,15.9f), well=1-Ramp(t,1.7f,4.3f);
  float jet=Gate(t,6,6.9f,11.8f,14.8f), port=Gate(t,11.3f,15,21.7f,24.9f);
  float air=Gate(t,21,24.65f,34.45f,37.7f), vapor=Gate(t,25.9f,28,30.4f,32.3f);
  float cloud=Gate(t,25,27,42.32f,43.77f), high=Gate(t,35,40,42,43.8f);
  float space=Gate(t,42.5f,44.1f,51,52.5f),orbit=Gate(t,53,58.5f,71.6f,74);
  float station=Gate(t,58,62,93,98),bridge=Gate(t,71,74,83.8f,87.3f),end=Ramp(t,93,101);
  float pool=Gate(t,72.16f,74.37f,74.69f,77.97f);
  float focus=Gate(t,29.4f,30.8f,31.9f,33);
  for(int y=0;y<H;y++)for(int x=0;x<W;x++) {
   int i=y*W+x,p=y*W*12+x*6;
   float a=(buf[p]+buf[p+3]+buf[p+W*6]+buf[p+W*6+3])*.25f;
   p++;float b=(buf[p]+buf[p+3]+buf[p+W*6]+buf[p+W*6+3])*.25f;
   p++;float c=(buf[p]+buf[p+3]+buf[p+W*6]+buf[p+W*6+3])*.25f;
   float lum=.25f*a+.625f*b+.125f*c;
   float k=Clamp((lum-175+station*24)/80f);
   float excess=Clamp((Math.Max(a,Math.Max(b,c))-188)*.015f);
   glow[i]=k*k*.76f+excess*excess*.24f;
   fine[i]=lum;
   if(bridge>0){
    mint[i]=Clamp((b-a-21)*.018f)*Clamp((b-154)*.019f);
    amber[i]=Clamp((a-c-34)*.02f)*Clamp((a-161)*.019f);
   }

  }
  if(bridge>0){
   Blur(mint,6);Blur(mint,10);Blur(amber,6);Blur(amber,10);
  }
  Blur(fine,4);Blur(fine,3);Blur(glow,5);Blur(glow,6);Array.Copy(glow,wide,N);Blur(wide,27);Blur(wide,35);
  Parallel.For(0,H,delegate(int y){
   for(int x=0;x<W;x++){
    int i=y*W+x;
    float X=x/640f-1,Y=y/360f-1;
    float car=Clamp(cab[i]),back=1-car;
    float shadow=S((X-.15f)*3.4f)*lift;
    float veil=(jet*(.46f+.54f*S((Y+.2f)*1.7f))*S((Y-.04f)*2.5f)+.19f*lift*S((Y+.7f)*1.5f))*(.97f-.85f*car);
    float scatter=focus*S((X+.4f)*.7f)*S((.65f-Y)*.85f);
    float v=1-(X*X+Y*Y)*(.044f+.046f*well+.018f*station);
    float s=(1+(.037f+.025f*station)*(1-X*X-Y*Y))*v;
    float fade=1-.18f*well*back-.49f*shadow-.092f*port*back-.51f*air*car-.11f*high*car;
    float exp=s*fade*(1-.052f*bridge);
    exp*=1-.185f*start*back-.274f*wellDark*car*S((X-.28f)*3.9f)-.143f*transit*car+.046f*sunlit-.073f*orbitBlue*back;
    float sunwash=Clamp(.69f-X*.41f-Y*.26f)*fogLift;
    float foreground=car*(.55f+.45f*S((-X+.3f)*2.8f));
    float lightpass=Gate(t,72.5f,74.15f,74.7f,76.65f);
    float exterior=stationFar*Clamp(1.07f+.15f*Y);
    float flare=glow[i]*(9+station*17+orbit*7)+wide[i]*(8+lift*7+orbit*19+station*7);
    float haze=.20f*veil+vapor*.048f+.049f*scatter+port*.015f*back+.035f*sunwash;
    float atm=Ramp(t,35,40)*Ramp(t,43.4f,42.4f);
    float engine=fog[i]*(1-.96f*car)*(1-.32f*air+.64f*orbit)*(.37f+.63f*S((fine[i]-48)/107));
    float under=Clamp(.85f-Y)*S(1-(X-.12f)*(X-.12f)*2.4f-Y*Y*3.9f);
    float cabinLight=pool*(.42f*car+.58f*under);
    float ar=engine*(t<45?85:46),ag=engine*(t<45?36:44),ab=engine*(t<45?10:61);
    float contrast=1.052f+.088f*port+.03f*station-.021f*cloud;
    float sat=.92f-.17f*port-.084f*air+.083f*space+.088f*station;
    for(int yy=0;yy<2;yy++)for(int xx=0;xx<2;xx++){
     int p=(y*2+yy)*W*6+6*x+xx*3;
     float a=buf[p],b=buf[p+1],c=buf[p+2],L=a*.25f+b*.625f+c*.125f;
     float hot=S((a-130)/90f)*S((a-c-2)/16f); float pass=air*car*Math.Max(hot,S((L-196)/37f)); float pixExp=exp+pass*(s-exp); float mid=Clamp(L*.015625f), white=Clamp((L-171)*.012f);
     float black=2.2f+2*port+2.6f*lift+cloud*3.6f-1.34f*station;
     float toe=(L-86)*(contrast-1)*mid+black+(.102f+.009f*station+.023f*port+.076f*car-.043f*cloud)*Math.Max(-34f,Math.Min(34f,L-fine[i]));
     float bloom=flare*(1-.79f*white);
     float metal=mid*(1-white)*car;
     float baseR=1.3f*lift+3.2f*port+2*station+2*end+2.1f*well+5.4f*space;
     float baseG=2*port+2.5f*station+1.5f*well+1.5f*lift;
     float baseB=1.5f*high+1.9f*station+4*space-2.7f*lift-3.2f*port;
     a=(L+(a-L)*sat+toe)*pixExp+bloom+baseR*mid+ar;
     b=(L+(b-L)*sat+toe)*pixExp+bloom*.957f+baseG*mid+ag;
     c=(L+(c-L)*sat+toe)*pixExp+bloom*.898f+baseB*mid+ab;
     a+=metal*(well*4-lift*4-air*3-orbit*3);
     b+=metal*(well*7+air+orbit*2.5f);
     c+=metal*(lift*2+air*3+orbit*7);
     float blue=back*(cloud+space*.8f)*S((Y+.6f)*.6f);
     a-=blue*14;b-=blue*7;c+=blue*1.5f;
     // Earth limb: suppress magenta in midtones. Keep the station and gold insulation neutral.
     float rim=space*back*Clamp((c-a)*.018f)*mid;
     a-=rim*5;b+=rim*4.3f;c+=rim*2;
     float ember=Clamp((a-c)*.018f)*Clamp((a-110)*.013f)*air*(1-car*.74f);
     a+=ember*18;b-=ember*4;c-=ember*12;
     float shell=mid*(1-white)*end*Clamp((L-23)*.022f);
     a+=shell*2.2f;b+=shell*2.5f;c+=shell*1.3f;
     float baseLift=(1-white)*mid;
     float mist=(1-car)*(1-white)*Clamp((L-55)*.017f);
     float rad=mist*(atm*.23f+transit*.139f);
     a+=(178-a)*rad;b+=(205-b)*rad;c+=(230-c)*rad;
     float cool=(1-car)*mid*orbitBlue;
     a-=cool*6;b+=cool*2;c+=cool*7;
     float sky=mist*(transit+port*.55f);a-=5*sky;b+=sky*1.2f;c+=sky*4;
     float warmth=fireFade*foreground*(.34f+.66f*Y*Y)*baseLift;
     a+=9*warmth;b+=1*warmth;c-=5*warmth;
     float heatcore=engine*Ramp(t,37,33)*Clamp((L-108)*.022f);
     a+=heatcore*23;b-=heatcore*6;c-=heatcore*23;
     float round=baseLift*(exterior*11+sunlit*4+lightpass*5);
     a+=round*1.12f;b+=round*.75f;c+=round*.56f;
     a+=(233-a)*haze;b+=(228-b)*haze;c+=(225-c)*haze;
     if(bridge>0){
      float glint=mint[i]*bridge,heat=amber[i]*bridge;
      float keyGreen=Clamp((b-a-16)*.0175f)*Clamp((b-132)*.015f)*bridge;
      float keyWarm=Clamp((a-c-32)*.012f)*Clamp((a-141)*.025f)*bridge;
      
      float bank=cabinLight*(11+mid*38)*(1-.75f*S((L-141)/83f));
      float scatterLight=(12*mid+4)*bridge*(1-white)*(.5f+.5f*under);
      a+=bank*.92f+scatterLight+45*heat-100*keyGreen;
      b+=bank+scatterLight*.84f;
      c+=bank*1.2f+scatterLight*.84f;
      a-=keyGreen*5;
      b+=19*heat+43*glint+14*keyGreen-5*keyWarm;
      c+=24*glint+12*heat-32*keyWarm;
      float k=bridge*Clamp(1.12f-white);
      a-=k*3;b+=k*1;c+=k*2;
     }
     float spill=bridge*Clamp((Math.Max(a,b)-c-32)*.015f);
     if(a>b){a+=spill*22;b+=spill*5;c-=spill*22;}else{b+=spill*13;c+=spill*17;}
     buf[p]=Byte(a);buf[p+1]=Byte(b);buf[p+2]=Byte(c);
    }
   }
  });
 }
 static void Main(string[] args){
  Load();var input=Console.OpenStandardInput();var output=Console.OpenStandardOutput();
  int from=int.Parse(args[0]),to=int.Parse(args[1]);
  for(int i=from;i<=to;i++){
   int k=0;while(k<buf.Length){int n=input.Read(buf,k,buf.Length-k);if(n==0)throw new EndOfStreamException();k+=n;}
   Filter(i);output.Write(buf,0,buf.Length);
   if(i%120==0)Console.Error.WriteLine("Frame "+i);
  }
 }
}





