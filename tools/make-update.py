"""Create a source-inclusive, signed delta from two already signed monolithic APKs."""
import sys,zipfile,hashlib,struct,subprocess,pathlib
base,target,old,new,key,dest,*sources=sys.argv[1:]
a,b=map(lambda p:pathlib.Path(p).read_bytes(),(base,target))
def blocks(p,data):
 with zipfile.ZipFile(p) as z:
  for e in z.infolist():
   i=e.header_offset+30+sum(struct.unpack_from('<HH',data,e.header_offset+26))
   if e.compress_size>=128:yield i,e.compress_size,hashlib.sha256(data[i:i+e.compress_size]).digest()
idx={h:i for i,n,h in blocks(base,a)}
head=struct.pack('>4I',0x4e585332,int(old),int(new),len(b))+hashlib.sha256(a).digest()+hashlib.sha256(b).digest()
sig=subprocess.check_output(['openssl','dgst','-sha256','-sign',key],input=head)
assert len(sig)==384
with zipfile.ZipFile(dest,'w',zipfile.ZIP_DEFLATED,compresslevel=2) as z:
 with z.open('update.bin','w') as out:
  out.write(sig+head);pos=0
  for i,n,h in sorted(blocks(target,b)):
   if h not in idx:continue
   if i>pos:out.write(struct.pack('>ii',-1,i-pos)+b[pos:i])
   out.write(struct.pack('>ii',idx[h],n));pos=i+n
  if pos<len(b):out.write(struct.pack('>ii',-1,len(b)-pos)+b[pos:])
 for f in sources:z.write(f,'source/'+pathlib.Path(f).name)
