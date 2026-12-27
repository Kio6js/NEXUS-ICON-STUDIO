#include <fstream>
#include <vector>
#include <iostream>
#include <filesystem>
#include <cassert>
using namespace std;
extern "C" unsigned char* WebPDecodeRGBA(const unsigned char*,size_t,int*,int*);
extern "C" void WebPFree(void*);
int main(int argc,char**argv){
 for(int i=1;i<argc;i++){
  ifstream s(argv[i],ios::binary); vector<unsigned char> bytes((istreambuf_iterator<char>(s)),{});
  int w,h;auto p=WebPDecodeRGBA(bytes.data(),bytes.size(),&w,&h);assert(p&&w==256&&h==256);
  int l=256,t=256,b=-1,r=-1;
  for(int y=0;y<h;y++)for(int x=0;x<w;x++)if(p[(y*w+x)*4+3]>85){l=min(l,x);t=min(t,y);r=max(r,x);b=max(b,y);}
  WebPFree(p);string id=filesystem::path(argv[i]).stem().string();
  assert(b>t&&r>l);
  if(id.find("ic_r193_nexus_")!=string::npos||id.find("eramono_")==0||id.find("erahyper_")==0){assert(l>=7&&l<=9&&t>=7&&t<=9&&b>=246&&b<=248&&r>=246&&r<=248);}else if(id.find("era")==0){assert(l==8&&t==8&&b==247&&r==247);}
  cout<<id<<" "<<l<<" "<<t<<" "<<255-r<<" "<<255-b<<"\n";
 }
}
