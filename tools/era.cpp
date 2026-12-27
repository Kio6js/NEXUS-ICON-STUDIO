// SPDX-License-Identifier: GPL-3.0-or-later
#include <fstream>
#include <filesystem>
#include <vector>
#include <cmath>
#include <algorithm>
#include <cassert>
using namespace std;
extern "C" unsigned char *WebPDecodeRGBA(const unsigned char*,size_t,int*,int*);
extern "C" size_t WebPEncodeRGBA(const unsigned char*,int,int,int,float,unsigned char**);
extern "C" void WebPFree(void*);
using Byte=unsigned char;
int main(int argc,char**argv){
 for(int a=2;a<argc;a++){
 filesystem::path path(argv[a]);ifstream in(path,ios::binary);
 vector<Byte> buf((istreambuf_iterator<char>(in)),{});int w,h;
 Byte* src=WebPDecodeRGBA(buf.data(),buf.size(),&w,&h);assert(src&&w==256&&h==256);
 int l=255,r=0,t=255,b=0;
 for(int y=0;y<256;y++)for(int x=0;x<256;x++)if(src[(y*256+x)*4+3]>85){l=min(l,x);r=max(r,x);t=min(t,y);b=max(b,y);}
 assert(r>l&&b>t);
 for(int year:{2007,2010,2012,2026}){
 Byte out[256*256*4]={};
 float scale=(year==2010?218.f:year==2012?226.f:236.f)/max(r-l+1,b-t+1);
 for(int y=0;y<256;y++)for(int x=0;x<256;x++){
 double dx=x-127.5,dy=y-127.5;
 double rad=year==2007?32:year==2010?42:year==2012?48:58;
 double u=abs(dx)-120+rad,v=abs(dy)-120+rad;
 double edge=rad-hypot(max(0.,u),max(0.,v))-min(0.,max(u,v));
 if(edge<-.5)continue;
 int sx=clamp(int(round((l+r)*.5+dx/scale)),0,255),sy=clamp(int(round((b+t)*.5+dy/scale)),0,255);
 Byte* pixel=src+4*(sy*256+sx);Byte* dst=out+4*(y*256+x);
 double noise=((x*37+y*947+(x*y)%97)%41-20)*.45;
 double alpha=(sx<l||sx>r||sy<t||sy>b)?0:pixel[3]/255.;
 double light=clamp((115-y+dx*dx*.0015)/126.,0.,1.);
 for(int k=0;k<3;k++){
 double ch=pixel[k],c=ch;
 if(year==2007){
 c=alpha*ch+(1-alpha)*(36+15*k);
 c=c*(.82+.18*light);
 if(y<108+dx*dx*.0015)c+=(255-c)*(.16+.29*light);
 if(edge<3)c=edge<1.6?47:c*.4+145;
 }else if(year==2010){
 double leather=(k==0?122:k==1?65:34)+noise+14*sin(y*.17);
 c=(ch*.91+(2-k)*10)*alpha+leather*(1-alpha);
 if(edge<12)c=leather+2*edge;
 if(edge>5&&edge<7&&fmod(x+y+512.,9.)<5)c=230-28*k;
 if(edge<2)c=55-10*k;
 if(edge>10&&edge<14)c*=.65;
 }else if(year==2012){
 double metal=163+64*sin((x+y)*.042)+22*cos(y*.09)+noise+k*6;
 c=ch*alpha+(1-alpha)*metal;
 if(edge<8)c=metal;
 if(edge<2||abs(edge-8)<1)c=49;
 if(edge>9)c=(c-128)*1.07+128+light*13;
 if(hypot(abs(dx)-92,abs(dy)-92)<4)c=abs(abs(dx)-abs(dy))<1.5?49:202;
 }else{
 double hue=sin((dx+dy)*.022+k*1.91)*43+135+k*26;
 c=alpha*ch+(1-alpha)*hue;
 double glint=.26*exp(-pow((x+y*.57-84)/26.,2))+.09*light;
 c+=glint*(255-c);
 if(edge<8)c=c*(edge/10)+hue*(1-edge/10);
 if(edge<2)c=c*.28+182;
 }
 dst[k]=clamp(int(c+.5),0,255);
 }
 dst[3]=round(255*min(1.,edge+.5));
 }
 Byte* data=nullptr;auto n=WebPEncodeRGBA(out,256,256,1024,89,&data);assert(n>0);
 auto dir=filesystem::path(argv[1])/to_string(year)/"drawable-nodpi";
 filesystem::create_directories(dir);ofstream dest(dir/path.filename(),ios::binary);dest.write((char*)data,n);assert(dest);WebPFree(data);
 }
 WebPFree(src);
 }}
