#!/usr/bin/env python3
"""Convert supplied archive into icon pack resources. Requires Pillow."""
import sys,zipfile,re,unicodedata,io,json,hashlib,struct,zlib
from pathlib import Path
from PIL import Image,ImageOps
import xml.etree.ElementTree as ET
base=Path(__file__).resolve().parents[1]/'app/src/main'
res=base/'res'
dr=res/'drawable-nodpi'
dr.mkdir(exist_ok=True,parents=True)
for p in list(dr.glob('ic_*.png'))+list(dr.glob('ic_*.webp')): p.unlink()
z=zipfile.ZipFile(sys.argv[1]); catalog=[]; used=set()
def slug(s):
 s=unicodedata.normalize('NFKD',s).encode('ascii','ignore').decode().lower()
 return re.sub('[^a-z0-9]+','_',s).strip('_') or 'icon'
def decode(raw):
 # Apple CgBI PNGs use raw deflate and premultiplied BGRA.
 if raw[12:16]!=b'CgBI':
  return ImageOps.exif_transpose(Image.open(io.BytesIO(raw))).convert('RGBA')
 def chunk(t,b):
  return struct.pack('>I',len(b))+t+b+struct.pack('>I',zlib.crc32(t+b)&0xffffffff)
 i=8; pieces=[]; ihdr=None
 while i+12<=len(raw):
  n=struct.unpack('>I',raw[i:i+4])[0]; t=raw[i+4:i+8]; b=raw[i+8:i+8+n]; i+=n+12
  if t==b'IHDR': ihdr=b
  if t==b'IDAT': pieces.append(b)
 w,h,depth,col,_,_,interlace=struct.unpack('>IIBBBBB',ihdr)
 assert depth==8 and col in (2,6) and interlace==0, (w,h,depth,col,interlace)
 data=zlib.decompress(b''.join(pieces),-15)
 assert len(data)==h*(1+w*(4 if col==6 else 3))
 png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',ihdr)+chunk(b'IDAT',zlib.compress(data))+chunk(b'IEND',b'')
 im=Image.open(io.BytesIO(png)).convert('RGBA')
 buf=bytearray(im.tobytes())
 for n in range(0,len(buf),4):
  b,g,r,a=buf[n:n+4]
  if a and a<255:
   r=min(255,(r*255+a//2)//a);g=min(255,(g*255+a//2)//a);b=min(255,(b*255+a//2)//a)
  buf[n:n+4]=bytes((r,g,b,a))
 return Image.frombytes('RGBA',im.size,bytes(buf))
def category(parts):
 if parts[1]=='3rd-party icons': return 'Third-party'
 if parts[1]=='Apple icons': return 'Archive extras'
 if parts[1]=='iPad': return 'Tablet'
 return 'Phone'
cats=['Phone','Third-party','Tablet','Archive extras']
for p in sorted(z.namelist(), key=str.casefold):
 parts=p.split('/')
 if len(parts)<3 or parts[1] not in ['3rd-party icons','Apple icons','iPad','iPhone & iPod touch'] or Path(p).suffix.lower() not in ['.jpg','.jpeg','.png','.webp','.ico']: continue
 raw=z.read(p)
 im=decode(raw)
 orig=list(im.size); im.thumbnail((512,512),Image.Resampling.LANCZOS)
 if im.width!=im.height:
  canvas=Image.new('RGBA',(max(im.size),)*2,(0,0,0,0))
  canvas.alpha_composite(im,((canvas.width-im.width)//2,(canvas.height-im.height)//2)); im=canvas
 cat=category(parts)
 stem=Path(p).stem.strip()
 name='ic_'+slug(cat)+'_'+slug(stem)
 if 'Uncropped icons' in parts: name+='_uncropped'
 if name in used: name+='_'+hashlib.sha1(p.encode()).hexdigest()[:8]
 used.add(name)
 im.save(dr/(name+'.png'),optimize=True)
 label=stem+(' · uncropped' if 'Uncropped icons' in parts else '')
 catalog.append(dict(name=name,label=label,stem=stem,category=cat,source='/'.join(parts[1:]),original_size=orig))
catalog.sort(key=lambda x:(cats.index(x['category']),x['label'].casefold(),x['source']))
# Separate source variants preserved. Use an original supplied mark only inside gallery;
# the application launcher mark is generated separately.
(base/'assets/catalog.json').write_text(json.dumps(catalog,ensure_ascii=False,indent=2))
def write_xml(root,name):
 ET.indent(root); dest=res/'xml'/name
 ET.ElementTree(root).write(dest,encoding='utf-8',xml_declaration=True)
 (base/'assets'/name).write_bytes(dest.read_bytes())
draw=ET.Element('resources')
for cat in cats:
 ET.SubElement(draw,'category',title=cat)
 for i in catalog:
  if i['category']==cat: ET.SubElement(draw,'item',drawable=i['name'])
write_xml(draw,'drawable.xml')
readme=z.read('iOS-6-Icons-main/README.md')
(base/'assets/ASSET_CREDITS.md').write_bytes(readme)
print('Imported',len(catalog),'icons')
