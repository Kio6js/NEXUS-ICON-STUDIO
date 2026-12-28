"""One-time import against 1.0.2, using the Lawnicons archive at the revision below."""
import sys,ctypes as ct,zipfile,hashlib,random,json,html,re,shutil,collections
from pathlib import Path
from xml.etree import ElementTree as ET
from PIL import Image,ImageDraw,ImageFilter
import numpy as np
z=zipfile.ZipFile(sys.argv[1])
assert z.comment.decode()=='06d4b7884b61bacc9381d8b93a9796f2ec400a65'
root=z.namelist()[0]
A=Path('app/src/main/assets');R=A.parent/'res'
def read(key):return json.loads((A/key).read_text())
packs=read('packages.json');cat=read('catalog.json')
assert len(cat)==5505
xml=ET.parse(A/'appfilter.xml');draw=ET.parse(A/'drawable.xml')
existing={i.get('component') for i in xml.iter('item')}
groups=collections.defaultdict(list)
for row in ET.fromstring(z.read(root+'app/assets/appfilter.xml')).iter('item'):
 c,d=row.get('component',''),row.get('drawable','')
 if row.get('drawableIgnore') or not re.fullmatch('ComponentInfo[{][^/{} ]+/[^/{} ]+[}]',c) or c in existing:continue
 pkg=c[14:].split('/')[0]
 if pkg in packs or not re.fullmatch('[a-z0-9_]+',d) or root+'svgs/'+d+'.svg' not in z.NameToInfo:continue
 groups[d].append((pkg,c,html.unescape(row.get('name') or d).split('~~')[-1].strip()))
print('Available',len(groups),flush=True)
lib=ct.CDLL('librsvg-2.so.2')
P=ct.c_void_p;I=ct.c_int
def api(n,t,*a):
 f=getattr(lib,n);f.argtypes=a;f.restype=t;return f
load=api('rsvg_handle_new_from_data',P,ct.c_char_p,ct.c_size_t,P)
get=api('rsvg_handle_get_pixbuf',P,P)
unref=api('g_object_unref',None,P)
w,h,stride,channels=[api('gdk_pixbuf_get_'+n,I,P) for n in ('width','height','rowstride','n_channels')]
pixels=api('gdk_pixbuf_get_pixels',P,P)
def glyph(data):
 handle=load(data,len(data),None)
 if not handle:return
 buf=get(handle);unref(handle)
 if not buf:return
 try:
  if channels(buf)!=4:return
  mask=Image.frombytes('RGBA',(w(buf),h(buf)),ct.string_at(pixels(buf),stride(buf)*h(buf)),'raw','RGBA',stride(buf),1).getchannel('A')
  if not mask.getbbox():return
  mask=mask.crop(mask.getbbox());mask.thumbnail((94,94),Image.Resampling.LANCZOS)
  out=Image.new('L',(160,160));out.paste(mask,((160-mask.width)//2,(160-mask.height)//2))
  if out.histogram()[255]>8400:return
  return out
 finally:unref(buf)
def plate(rgb):
 q=Image.new('L',(640,640));ImageDraw.Draw(q).rounded_rectangle((32,32,607,607),137,fill=255)
 q=q.resize((160,160),Image.Resampling.LANCZOS)
 y,x=np.mgrid[:160,:160]/160
 c=np.array(list(bytes.fromhex(rgb)),float)
 shine=.26*np.exp(-((x-.35)**2+(y-.10)**2)/.13)+.18*(y<.38+.44*(x-.5)**2)
 bg=c[None,None,:]*(1.02-.57*y[:,:,None])
 bg+=(255-bg)*shine[:,:,None]
 bg+=np.exp(-((x-.6)**2+(y-.96)**2)/.06)[:,:,None]*38
 im=Image.fromarray(np.uint8(bg.clip(0,255))).convert('RGBA');im.putalpha(q)
 edge=Image.new('RGBA',im.size);r=ImageDraw.Draw(edge)
 r.rounded_rectangle((10,10,149,149),32,outline='#ffffff69',width=2)
 r.arc((11,10,148,75),205,330,fill='#ffffff55')
 return Image.alpha_composite(im,edge)
plates=[plate(c) for c in '007a96 154dc9 5632ba a828ac c12c71 c23951 d45c27 007a61 008589 2d6187 955440 273955'.split()]
def art(mask,i):
 im=plates[i%len(plates)].copy()
 s=Image.new('L',im.size);s.paste(mask,(0,3));s=s.filter(ImageFilter.GaussianBlur(2))
 im.paste((0,18,45,255),mask=s.point(lambda x:x//2))
 im.paste('white',mask=mask)
 return im
random.seed(200)
rank='proton signal telegram android google samsung nothing xiaomi firefox foss github simple spotify iran banking messenger reddit matrix game emulator vpn'.split()
def score(k):
 rows=groups[k];p=rows[0][0]
 return (p.startswith(('ir.','com.ir.','org.fdroid.','com.termux.')) or any(x in k for x in rank),min(8,len(rows)),random.random())
seen=set();added={};idx=0
for entry in cat:
 if entry['name'].startswith('ic_aurora_'):
  mask=glyph(z.read(root+entry['source'].split('/',1)[1]))
  seen.add(hashlib.sha256(mask.tobytes()).digest())
assert len(seen)==4000
ET.SubElement(draw.getroot(),'category',title='Borealis 2000')
with (A/'margins.txt').open('a') as f:
 for d in sorted(groups,key=score,reverse=True):
  rows=[t for t in groups[d] if t[0] not in packs and t[1] not in existing]
  if not rows:continue
  mask=glyph(z.read(root+'svgs/'+d+'.svg'))
  if not mask:continue
  fingerprint=hashlib.sha256(mask.tobytes()).digest()
  if fingerprint in seen:continue
  seen.add(fingerprint)
  icon='ic_borealis_'+d
  im=art(mask,fingerprint[0])
  im.save(R/'drawable-nodpi'/(icon+'.webp'),quality=85,method=2)
  f.write(icon+' 8 8 8 8\n')
  for pkg,c,_ in rows:
   if c in existing:continue
   existing.add(c);added[pkg]=packs[pkg]=icon
   ET.SubElement(xml.getroot(),'item',component=c,drawable=icon)
  label=rows[0][2] or d
  cat.append(dict(name=icon,label=label,stem=label,category='Borealis 2000',source='Lawnicons/svgs/'+d+'.svg',packages=sorted({t[0] for t in rows})))
  ET.SubElement(draw.getroot(),'item',drawable=icon)
  idx+=1
  if idx%500==0:print(idx,flush=True)
  if idx==2000:break
assert idx==2000
for key,obj in [('packages.json',packs),('catalog.json',cat)]:
 (A/key).write_text(json.dumps(obj,ensure_ascii=False,separators=(',',':')))
with (A/'mtz_regular.tsv').open('a') as f:
 for pkg in sorted(added):f.write(pkg+'\t'+added[pkg]+'\n')
for k,obj in [('appfilter.xml',xml),('drawable.xml',draw)]:
 ET.indent(obj);obj.write(A/k,encoding='utf-8',xml_declaration=True);shutil.copyfile(A/k,R/'xml'/k)
print(len(cat),len(packs),len(list(xml.iter('item'))))
