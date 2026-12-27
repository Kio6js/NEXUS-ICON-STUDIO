"""Original retro visual interpretations for the user's 24 uncovered Android apps.
No proprietary logo files or game character art are imported.
Run after the original import and normalization scripts.
"""
from pathlib import Path
import json, re, math
import numpy as np
from PIL import Image,ImageDraw,ImageFont,ImageFilter,ImageChops
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1];BASE=ROOT/'app/src/main';D=BASE/'res/drawable-nodpi'
N=256; K=3; W=N*K
white='#F8FBF7';silver='#DEE7ED';gold='#FFD77D';black='#1B2937'
def rgb(h): return tuple(int(h[i:i+2],16) for i in (1,3,5))
def pos(p):return tuple(int(i*K) for i in p)
def points(p):return [pos(i) for i in p]
class Brush:
 def __init__(self):self.im=Image.new('RGBA',(W,W));self.d=ImageDraw.Draw(self.im)
 def poly(self,p,c):self.d.polygon(points(p),fill=c)
 def ellipse(self,b,c,outline=None,width=1):self.d.ellipse(pos(b),fill=c,outline=outline,width=width*K)
 def rr(self,b,r,c,outline=None,width=1):self.d.rounded_rectangle(pos(b),radius=r*K,fill=c,outline=outline,width=width*K)
 def line(self,p,c,w=6):
  self.d.line(points(p),fill=c,width=w*K,joint='curve')
  for x,y in [p[0],p[-1]]:self.ellipse((x-w/2,y-w/2,x+w/2,y+w/2),c)
 def arc(self,b,a,z,c,w=6):self.d.arc(pos(b),start=a,end=z,fill=c,width=w*K)
 def text(self,x,y,t,s,c=white):
  try:f=ImageFont.truetype('DejaVuSans-Bold.ttf',s*K)
  except OSError:f=ImageFont.load_default(size=s*K)
  self.d.text(pos((x,y)),t,font=f,fill=c,anchor='mm',stroke_width=0)
def star(b,x,y,r,c,inner=.28,n=4):
 p=[]
 for i in range(n*2):
  a=-math.pi/2+i*math.pi/n;rr=r if i%2==0 else r*inner;p.append((x+rr*math.cos(a),y+rr*math.sin(a)))
 b.poly(p,c)
def shield(b,c=white):
 b.poly([(128,47),(195,73),(189,142),(169,176),(128,211),(87,176),(67,142),(61,73)],c)
 b.poly([(128,64),(179,84),(174,137),(157,167),(128,192),(99,167),(82,137),(77,84)],'#7CA5BE')
def lock(b,c=white):
 b.arc((105,95,151,144),180,360,c,10)
 b.rr((94,120,162,169),11,c)
 b.ellipse((121,134,135,148),'#344960');b.rr((125,143,131,155),3,'#344960')
def draw(name,b):
 if name=='Arman VPN':
  shield(b);lock(b)
 elif name=='blu':
  b.rr((43,63,213,185),17,'#D9F2FF')
  b.rr((49,71,207,97),12,'#78BEF0')
  b.line([(61,131),(87,118),(111,138),(145,119),(181,136),(194,128)],'#267FC1',9)
  b.text(128,160,'blu',28,'#1D6FBA')
 elif name=='Chand':
  for x,y,c in [(105,152,'#DFA844'),(141,129,'#F6CB6B'),(164,165,'#E1B050')]:
   b.ellipse((x-33,y-33,x+33,y+33),c,'#FFE8A2',4)
   b.ellipse((x-23,y-23,x+23,y+23),None,'#AD7E36',3)
  b.line([(54,104),(88,79),(119,98),(166,56),(196,56)],white,8)
  b.poly([(193,45),(214,56),(193,71)],white)
 elif name=='Chess':
  b.poly([(69,191),(78,166),(94,158),(93,141),(81,146),(65,130),(82,106),(107,84),(120,51),(137,75),(161,71),(177,99),(183,134),(166,158),(178,174),(186,191)],'#F7EADC')
  b.ellipse((125,90,138,103),'#624431')
  b.rr((62,189,195,207),8,'#E7D0AC')
  b.line([(91,158),(121,172),(163,161)],'#B69678',5)
 elif name=='Claude':
  for i in range(12):
   a=i*math.pi/6+.15; radi=72+(i%3)*8
   b.line([(128+24*math.cos(a),128+24*math.sin(a)),(128+radi*math.cos(a),128+radi*math.sin(a))],white,15)
  b.ellipse((103,103,153,153),'#FFF1D5')
 elif name=='CPU-Z':
  b.rr((68,66,188,190),17,'#CDC1F5')
  for i in (85,108,131,154,177):
   b.line([(i,48),(i,66)],silver,7);b.line([(i,190),(i,209)],silver,7)
   b.line([(49,i),(68,i)],silver,7);b.line([(188,i),(209,i)],silver,7)
  b.rr((82,81,174,175),9,'#4E437E');b.text(128,116,'CPU',28);b.text(128,148,'Z',31,'#CFC4FF')
 elif name=='DarkTunnel':
  for r,c in [(77,'#8D8DD9'),(55,'#6369A9'),(34,'#3E4E8A')]:
   b.ellipse((128-r,128-r,128+r,128+r),None,c,11)
  lock(b)
 elif name=='DeepSeek':
  b.ellipse((52,99,184,172),'#D6F4FF')
  b.poly([(166,120),(197,94),(211,108),(185,140),(189,154),(157,146)],'#D6F4FF')
  b.ellipse((77,117,91,131),'#23629F')
  b.arc((71,119,148,163),2,145,'#74B7E5',5)
  b.line([(112,91),(108,74),(118,60)],'#D6F4FF',6)
 elif name=='Digikala':
  b.rr((56,84,200,205),17,'#F7F1EC')
  b.arc((88,45,168,121),180,360,'#F7F1EC',13)
  b.line([(90,132),(112,155),(167,113)],'#D13F45',13)
 elif name=='exteraGram':
  b.poly([(48,121),(208,62),(173,204),(120,157),(85,185),(94,143)],white)
  b.poly([(94,143),(185,80),(120,157)],'#F2B9B9');b.poly([(94,143),(85,185),(120,157)],'#E6A0A0')
 elif name=='Genshin Impact':
  b.poly([(36,177),(90,95),(121,130),(161,70),(220,177)],'#D3E5DA')
  b.poly([(78,112),(90,95),(121,130),(107,125)],white);b.poly([(139,105),(161,70),(187,110),(161,99)],white)
  star(b,119,64,23,gold);star(b,196,62,12,white)
  b.line([(54,197),(200,197)],gold,7)
 elif name=='Glyph':
  for x,y,r in [(75,85,25),(180,88,20),(130,167,26)]:
   b.arc((x-r,y-r,x+r,y+r),15,285,'#F7F7EC',11)
  b.rr((111,117,145,130),5,'#F7F7EC')
  b.rr((112,49,143,61),5,'#F7F7EC')
 elif name=='Gram':
  b.poly([(128,45),(211,105),(128,211),(45,105)],'#E9F7FF')
  b.poly([(128,45),(211,105),(128,104),(45,105)],'#B8E9FC')
  star(b,128,127,46,'#258EC9',.34)
 elif name=='Grok':
  b.ellipse((62,62,194,194),None,'#EAEEF0',13)
  b.poly([(98,172),(169,72),(156,117),(199,117),(137,196),(145,145)],white)
  star(b,66,60,13,'#ACC5D2')
 elif name=='Hitman BMR':
  b.rr((52,97,204,194),12,'#D4C8B8')
  b.rr((103,71,153,102),7,None,'#D4C8B8',9)
  b.line([(55,128),(201,128)],'#AFA18F',5)
  b.rr((113,119,143,145),5,'#625849')
  b.poly([(116,48),(140,48),(134,76),(148,108),(128,133),(108,108),(122,76)],'#C95553')
 elif name=='Muse':
  b.rr((48,76,208,192),18,'#EEF6FF')
  b.rr((63,90,193,178),10,'#65589F')
  b.poly([(104,107),(104,162),(156,134)],'#FFF4E9')
  for x,y,r in [(184,64,20),(205,105,12)]:star(b,x,y,r,'#FFD997')
 elif name=='MyRighTel':
  b.rr((82,53,174,203),18,white)
  b.rr((93,74,163,171),8,'#9D69B5');b.ellipse((122,181,134,193),'#9D69B5')
  b.arc((52,48,204,178),205,250,'#E3C1FC',9);b.arc((52,48,204,178),290,335,'#E3C1FC',9)
 elif name=='PixelLab':
  b.rr((55,56,201,201),15,'#E2F1FD')
  b.rr((65,66,191,191),7,'#2269B0')
  b.text(118,128,'P',76)
  b.poly([(162,148),(189,121),(203,135),(175,163),(153,168)],'#FFE0A2')
 elif name=='Play Games':
  b.rr((49,85,207,172),35,'#E5F3DF')
  b.ellipse((45,120,110,189),'#E5F3DF');b.ellipse((146,120,211,189),'#E5F3DF')
  b.line([(84,113),(84,152)],'#4D8864',10);b.line([(64,132),(103,132)],'#4D8864',10)
  for x,y,c in [(165,117,'#CE665A'),(184,135,'#D8A348'),(147,135,'#5A96CC'),(165,153,'#4E9E77')]:b.ellipse((x-7,y-7,x+7,y+7),c)
 elif name=='Psiphon':
  shield(b,'#FDE5D0')
  b.rr((103,88,140,169),14,'#DC753B')
  b.ellipse((119,88,166,135),'#DC753B')
  b.ellipse((128,99,153,124),'#FDE5D0')
 elif name=='RocketTunnel':
  b.arc((50,62,206,207),180,360,'#CAA7EC',13)
  b.poly([(128,51),(159,88),(153,145),(128,170),(103,145),(97,88)],white)
  b.ellipse((117,96,139,118),'#795C9A')
  b.poly([(103,140),(80,169),(115,159)],'#EFC6A5');b.poly([(153,140),(176,169),(141,159)],'#EFC6A5')
  b.poly([(114,174),(128,211),(142,174)],'#FFD17B')
 elif name=='Safety':
  shield(b,'#F5FFF2')
  b.ellipse((99,103,157,161),'#4E9D77');b.line([(114,132),(142,132)],white,9);b.line([(128,118),(128,146)],white,9)
 elif name=='Wild Rift':
  b.poly([(128,47),(201,73),(190,159),(128,208),(66,159),(55,73)],'#D9BF80')
  b.poly([(128,65),(184,85),(175,150),(128,189),(81,150),(72,85)],'#294C6A')
  b.poly([(128,58),(139,104),(131,167),(117,167),(121,103)],'#E8F2ED')
  b.line([(102,148),(151,148)],'#E5C572',9);b.rr((123,152,133,186),4,'#C9A85E')
  star(b,165,87,13,'#D9EAFC')
 elif name=='ZArchiver Pro':
  b.rr((70,52,186,208),13,'#E9E9D9')
  b.poly([(152,52),(186,86),(152,86)],'#B9C7AF')
  for y in range(67,157,14):
   b.rr((118+(y//14%2)*5,y,135+(y//14%2)*5,y+10),2,'#648C57')
  b.rr((115,155,145,182),7,'#6A955D');b.ellipse((124,163,136,175),'#E9E9D9')
  b.text(128,192,'ZIP',15,'#58754F')
styles={
'Arman VPN':('#609DCB','#245B8D'),'blu':('#4BA7F2','#0E4A9E'),'Chand':('#64A296','#326757'),'Chess':('#A9896A','#5A3C30'),
'Claude':('#DC9F73','#A45137'),'CPU-Z':('#9B80DA','#514283'),'DarkTunnel':('#555B83','#181B36'),'DeepSeek':('#409BE3','#2051A0'),
'Digikala':('#EB7379','#AA2939'),'exteraGram':('#F36F70','#B82A43'),'Genshin Impact':('#7DB8BE','#346372'),'Glyph':('#747A83','#22262C'),
'Gram':('#50BCF4','#1962B8'),'Grok':('#59606A','#171B24'),'Hitman BMR':('#615B5D','#29232C'),'Muse':('#8A7FD2','#3B3B8D'),
'MyRighTel':('#B480CB','#69368C'),'PixelLab':('#5EB2F1','#235C9D'),'Play Games':('#80C592','#347549'),'Psiphon':('#F4A365','#AB4E31'),
'RocketTunnel':('#AD7CD1','#63468B'),'Safety':('#83C7A5','#39765E'),'Wild Rift':('#69A2B2','#29475D'),'ZArchiver Pro':('#A4C384','#557742')}
# Shared squircle mask, same proportions as v1.1.
mask=Image.new('L',(W,W));ImageDraw.Draw(mask).rounded_rectangle(pos((5,5,251,251)),radius=round(246*.23*K),fill=255)
def background(top,bot):
 y,x=np.mgrid[0:W,0:W];yf=y/(W-1);xf=x/(W-1)
 weight=yf[:,:,None];a=np.array(rgb(top));z=np.array(rgb(bot));out=a*(1-weight)+z*weight
 light=22*np.exp(-((xf-.31)**2/.31+(yf-.05)**2/.14))+7*np.sin((xf+yf)*math.pi*34)
 light*=.72
 gloss=np.maximum(0,(.49-yf))*31
 v=np.uint8(np.clip(out+light[:,:,None]+gloss[:,:,None],0,255))
 im=Image.fromarray(v,'RGB').convert('RGBA');im.putalpha(mask)
 d=ImageDraw.Draw(im);d.rounded_rectangle(pos((6,6,250,250)),radius=round(246*.23*K),outline=(255,255,255,60),width=K)
 im.putalpha(mask);return im
def finish(g,top,bot):
 bg=background(top,bot);sh=Image.new('RGBA',(W,W));sh.putalpha(g.getchannel('A').filter(ImageFilter.GaussianBlur(3*K)).point(lambda a:int(a*.47)))
 bg.alpha_composite(sh,(0,4*K));bg.alpha_composite(g)
 bg.putalpha(mask);return bg.resize((N,N),Image.Resampling.LANCZOS)
catalog=json.loads((BASE/'assets/catalog.json').read_text())
catalog=[i for i in catalog if i.get('category')!='Device additions']
mapping=[]
for line in (ROOT/'tools/device-apps.tsv').read_text().splitlines():
 if not line or line.startswith('#'):continue
 label,pkg,activity=line.split('|')
 b=Brush();draw(label,b);icon=finish(b.im,*styles[label])
 id='ic_device_'+re.sub('[^a-z0-9]+','_',label.lower()).strip('_')
 icon.save(D/(id+'.png'),optimize=True)
 catalog.append(dict(name=id,label=label,stem=label,category='Device additions',source='Original Nexus retro illustration (user-reported app)',original_size=[N,N],normalized_size=[N,N]))
 mapping.append(f'{label}|Device additions|{pkg}|{activity}')
# Fallback layers are not gallery entries: only for launchers that implement the standard.
fallback=background('#6A7586','#283241').resize((N,N),Image.Resampling.LANCZOS)
fallback.save(D/'fallback_retro_back.png',optimize=True)
inverse=Image.new('RGBA',(W,W),(0,0,0,255));inverse.putalpha(ImageChops.invert(mask));inverse.resize((N,N),Image.Resampling.LANCZOS).save(D/'fallback_retro_mask.png',optimize=True)
# A subtle sheen along the upper rim, not an opaque area over the app symbol.
overlay=Image.new('RGBA',(W,W));od=ImageDraw.Draw(overlay)
od.arc(pos((7,7,249,249)),182,358,fill=(255,255,255,25),width=2*K)
overlay.putalpha(ImageChops.multiply(overlay.getchannel('A'),mask));overlay.resize((N,N),Image.Resampling.LANCZOS).save(D/'fallback_retro_rim.png',optimize=True)
(BASE/'assets/catalog.json').write_text(json.dumps(catalog,ensure_ascii=False,indent=2))
root=ET.Element('resources')
for cat in ['Phone','Third-party','Tablet','Archive extras','Retro additions','Device additions']:
 ET.SubElement(root,'category',title=cat)
 for i in catalog:
  if i['category']==cat:ET.SubElement(root,'item',drawable=i['name'])
ET.indent(root)
for p in [BASE/'assets/drawable.xml',BASE/'res/xml/drawable.xml']:ET.ElementTree(root).write(p,encoding='utf-8',xml_declaration=True)
p=ROOT/'tools/mapping.tsv'
lines=[l for l in p.read_text().splitlines() if '|Device additions|' not in l]
p.write_text('\n'.join(lines+mapping)+'\n')
print('Generated',len(mapping),'device-specific original icons and fallback layers; total',len(catalog))
