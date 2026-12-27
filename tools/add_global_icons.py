"""Create original high-gloss retro illustrations for the Global release.
Independent artwork, no imported game logos/characters or graphics from mapping references.
"""
from pathlib import Path
import json,re,math,unicodedata,hashlib
import numpy as np
from PIL import Image,ImageDraw,ImageFont,ImageFilter,ImageChops
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]; BASE=ROOT/'app/src/main'; D=BASE/'res/drawable-nodpi'
N=256; K=2; W=N*K
def rgba(s): return tuple(int(s[i:i+2],16) for i in (0,2,4))
def xy(a):return tuple(round(x*K) for x in a)
def pts(a):return [xy(p) for p in a]
ivory='#F9F6E9';metal='#DCE5EB';gold='#F4CD73';ink='#27384A';blue='#659FD2'
class Brush:
 def __init__(self):self.im=Image.new('RGBA',(W,W));self.d=ImageDraw.Draw(self.im)
 def poly(self,p,c):self.d.polygon(pts(p),fill=c)
 def box(self,b,r,c,outline=None,width=1):self.d.rounded_rectangle(xy(b),radius=round(r*K),fill=c,outline=outline,width=round(width*K))
 def ell(self,b,c,outline=None,width=1):self.d.ellipse(xy(b),fill=c,outline=outline,width=round(width*K))
 def line(self,p,c,w=6):
  self.d.line(pts(p),fill=c,width=round(w*K),joint='curve')
  for x,y in (p[0],p[-1]):self.ell((x-w/2,y-w/2,x+w/2,y+w/2),c)
 def arc(self,b,a,z,c,w=6):self.d.arc(xy(b),a,z,fill=c,width=round(w*K))
 def text(self,x,y,t,s,c=ivory):
  try:f=ImageFont.truetype('DejaVuSans-Bold.ttf',s*K)
  except OSError:f=ImageFont.load_default(size=s*K)
  self.d.text(xy((x,y)),t,font=f,fill=c,anchor='mm')
def star(b,x,y,r,c,n=5,inner=.45):
 b.poly([(x+(r if i%2==0 else r*inner)*math.cos(i*math.pi/n-math.pi/2),y+(r if i%2==0 else r*inner)*math.sin(i*math.pi/n-math.pi/2)) for i in range(n*2)],c)
def shield(b):
 b.poly([(128,44),(193,66),(189,127),(165,163),(128,190),(91,163),(67,127),(63,66)],ivory)
 b.poly([(128,59),(178,77),(173,122),(156,150),(128,172),(100,150),(83,122),(78,77)],blue)
def lock(b):
 b.arc((103,69,153,125),180,360,metal,12);b.box((90,105,166,160),11,ivory);b.ell((121,118,135,132),ink);b.box((125,130,131,143),3,ink)
def film(b):
 b.box((49,63,207,166),15,ivory);b.box((68,77,188,151),8,ink)
 for x in (85,110,135,160,185):
  b.box((x-5,63,x+4,72),2,ink);b.box((x-5,157,x+4,166),2,ink)
 b.poly([(115,91),(115,138),(157,114)],gold)
def person(b):
 b.ell((103,54,153,104),ivory);b.box((67,111,189,177),32,ivory);b.arc((82,102,174,178),190,350,metal,5)
def bag(b):
 b.arc((88,40,168,113),180,360,ivory,13);b.box((57,78,199,181),16,ivory)
 b.line([(79,116),(176,116)],blue,8)
def music(b):
 b.box((106,63,118,151),3,ivory);b.box((173,51,185,134),3,ivory)
 b.poly([(107,69),(185,47),(185,66),(107,89)],ivory)
 b.ell((70,137,118,168),ivory);b.ell((137,121,185,153),ivory)
def chat(b,x0=51,y0=58,x1=205,y1=158,c=ivory):
 b.box((x0,y0,x1,y1),32,c);b.poly([(x0+20,y1-8),(x0+13,y1+27),(x0+67,y1-4)],c)
 for x in (x0+38,(x0+x1)//2,x1-38):b.ell((x-6,(y0+y1)//2-6,x+6,(y0+y1)//2+6),blue)
def doc(b):
 b.box((77,44,179,185),10,ivory);b.poly([(145,44),(179,79),(145,79)],metal)
 for y in (95,114,133,152):b.line([(94,y),(161 if y!=152 else 139,y)],blue,6)
def controller(b):
 b.box((55,74,201,157),29,ivory);b.ell((52,114,106,177),ivory);b.ell((150,114,204,177),ivory)
 b.line([(83,98),(83,139)],ink,10);b.line([(63,119),(103,119)],ink,10)
 for x,y,c in [(166,103,'#CD6A62'),(184,122,gold),(148,122,blue),(166,140,'#5CA37B')]:b.ell((x-7,y-7,x+7,y+7),c)
def draw(b,k):
 if k=='music':music(b)
 elif k=='thread':
  b.arc((61,57,195,180),25,330,ivory,16);b.arc((102,88,174,154),60,375,ivory,12);b.line([(143,89),(161,116),(151,143)],ivory,10)
 elif k=='chat':chat(b)
 elif k=='twochat':
  b.box((86,46,210,133),25,metal);b.poly([(187,124),(193,151),(157,125)],metal);chat(b,43,84,167,168,ivory)
 elif k=='phone':
  b.poly([(69,49),(104,55),(116,89),(94,108),(123,144),(144,158),(165,135),(200,154),(201,176),(185,189),(152,185),(101,154),(64,112),(55,73)],ivory)
 elif k=='person':person(b)
 elif k=='camera':
  b.box((52,77,204,166),14,metal);b.box((81,58,128,81),5,ivory);b.ell((91,75,171,155),ink,ivory,5);b.ell((107,91,155,139),blue,metal,4);b.ell((119,96,135,109),ivory)
 elif k=='doc':doc(b)
 elif k=='slide':
  b.box((51,56,205,151),11,ivory);b.box((64,68,192,139),4,ink)
  b.line([(81,121),(115,88),(142,108),(174,79)],gold,7);b.line([(128,151),(128,175)],ivory,7);b.line([(100,175),(156,175)],ivory,7)
 elif k=='check':
  b.ell((58,45,198,185),None,ivory,16);b.line([(89,114),(116,142),(170,82)],ivory,14)
 elif k=='grid':
  b.box((64,52,192,180),13,ivory)
  for row in range(3):
   for col in range(3):b.box((78+35*col,66+33*row,105+35*col,91+33*row),4,blue if (row+col)%2==0 else metal)
 elif k=='globe':
  b.ell((58,46,198,186),None,ivory,10);b.ell((95,46,161,186),None,ivory,7);b.line([(60,116),(196,116)],ivory,7)
  b.arc((65,71,191,157),190,350,ivory,7);b.arc((65,77,191,163),10,170,ivory,7)
 elif k=='shield':shield(b);b.line([(100,115),(121,137),(157,98)],ivory,10)
 elif k=='lock':shield(b);lock(b)
 elif k=='car':
  b.poly([(71,91),(91,61),(166,61),(187,91),(201,107),(201,155),(55,155),(55,107)],ivory)
  b.poly([(91,72),(165,72),(178,97),(78,97)],blue)
  b.ell((59,141,95,178),ink,metal,4);b.ell((161,141,197,178),ink,metal,4);b.box((67,113,94,127),5,gold);b.box((162,113,189,127),5,gold)
 elif k=='home':
  b.poly([(46,112),(128,43),(210,112),(194,112),(194,180),(62,180),(62,112)],ivory)
  b.box((112,132,144,179),3,blue);b.box((77,121,101,143),3,blue);b.box((155,121,179,143),3,blue)
 elif k=='bag':bag(b)
 elif k=='book':
  b.box((56,57,129,176),10,ivory);b.box((128,57,201,176),10,metal);b.line([(128,64),(128,170)],blue,5)
  for x in (68,143):
   for y in (90,113,135):b.line([(x,y),(x+45,y)],blue,4)
 elif k=='search':
  b.ell((56,47,162,153),None,ivory,15);b.line([(147,137),(200,185)],ivory,17)
 elif k=='horn':
  b.poly([(59,98),(116,98),(194,58),(194,168),(116,128),(59,128)],ivory);b.line([(100,132),(111,172)],metal,14)
  b.arc((179,73,225,155),-70,70,gold,6)
 elif k=='pin':
  b.poly([(74,115),(128,193),(182,115)],ivory);b.ell((69,42,187,160),ivory);b.ell((103,73,153,123),blue);b.ell((117,83,138,102),metal)
 elif k=='film':film(b)
 elif k=='tv':
  b.line([(96,49),(128,72),(162,45)],metal,8);b.box((47,73,209,171),18,ivory);b.box((61,86,180,155),10,ink);b.poly([(107,97),(107,144),(150,120)],gold);b.ell((186,105,199,118),blue);b.ell((186,134,199,147),blue)
 elif k=='bank':
  b.poly([(48,89),(128,43),(208,89)],ivory);b.box((53,92,203,105),4,metal)
  for x in (77,115,153,185):b.box((x-7,106,x+7,164),3,ivory)
  b.box((48,165,208,181),4,ivory)
 elif k=='card':
  b.box((43,72,213,168),17,ivory);b.box((49,86,207,104),3,ink);b.box((60,123,89,144),4,gold);b.line([(145,146),(194,146)],blue,7)
 elif k=='sim':
  b.poly([(78,45),(150,45),(183,78),(183,185),(78,185)],ivory);b.box((98,83,163,147),9,gold)
  b.line([(130,84),(130,146)],'#AD8A43',4);b.line([(98,115),(163,115)],'#AD8A43',4)
 elif k=='food':
  b.ell((63,60,193,190),None,ivory,11);b.ell((92,89,164,161),None,metal,5);b.line([(46,53),(46,175)],ivory,7);b.line([(210,53),(210,175)],ivory,7)
  for x in (31,46,61):b.line([(x,53),(x,86)],ivory,6)
 elif k=='cart':
  b.poly([(63,65),(208,86),(187,148),(83,148)],ivory);b.line([(48,50),(64,61),(87,157),(190,157)],metal,8);b.ell((91,164,115,186),ivory);b.ell((166,164,190,186),ivory)
 elif k=='bill':
  doc(b);b.line([(103,127),(147,127)],gold,9);b.line([(111,146),(145,146)],gold,7)
 elif k=='brush':
  b.poly([(145,52),(167,43),(180,55),(163,80),(111,137),(92,122)],metal);b.ell((67,124,118,180),ivory);b.poly([(77,153),(60,184),(111,172)],gold)
 elif k=='leaf':
  b.poly([(60,160),(79,97),(122,54),(191,48),(202,70),(177,130),(137,163),(60,178)],ivory);b.line([(66,176),(163,79)],'#70A27D',7)
 elif k=='cone':
  b.poly([(128,45),(186,170),(70,170)],'#FFC16A');b.poly([(107,92),(149,92),(159,113),(97,113)],ivory);b.poly([(87,138),(169,138),(179,158),(77,158)],ivory);b.box((56,168,200,183),6,metal)
 elif k=='play':
  b.ell((56,44,200,188),ivory);b.poly([(107,80),(107,151),(168,116)],blue)
 elif k=='star':
  star(b,128,113,73,ivory,5,.45);star(b,128,113,35,gold,5,.43)
 elif k=='target':
  b.ell((58,45,198,185),None,ivory,12);b.ell((91,78,165,152),None,metal,9);b.ell((118,105,138,125),gold)
  for p in [[(128,43),(128,73)],[(128,158),(128,188)],[(57,115),(86,115)],[(169,115),(199,115)]]:b.line(p,ivory,7)
 elif k=='helmet':
  b.ell((66,47,190,171),ivory);b.box((65,98,191,170),19,ivory);b.box((78,100,181,140),12,ink);b.line([(98,149),(158,149)],metal,5)
 elif k=='castle':
  b.poly([(57,183),(57,80),(73,80),(73,101),(91,101),(91,65),(110,65),(110,83),(146,83),(146,65),(165,65),(165,101),(183,101),(183,80),(199,80),(199,183)],ivory);b.box((110,141,146,183),15,ink)
 elif k=='cube':
  b.poly([(128,45),(195,83),(128,121),(61,83)],ivory);b.poly([(61,83),(128,121),(128,188),(61,150)],metal);b.poly([(195,83),(128,121),(128,188),(195,150)],blue)
 elif k=='flame':
  b.poly([(128,41),(159,82),(169,65),(195,127),(180,167),(142,186),(97,177),(68,149),(68,114),(94,77),(101,110)],gold)
  b.poly([(128,102),(151,128),(155,157),(130,180),(107,165),(102,141)],ivory)
 elif k=='train':
  b.box((72,45,184,166),21,ivory);b.box((85,59,171,111),10,blue);b.ell((88,126,109,147),ink);b.ell((147,126,168,147),ink);b.line([(94,166),(77,188)],metal,9);b.line([(162,166),(180,188)],metal,9)
 elif k=='crown':
  b.poly([(50,70),(86,107),(128,48),(170,107),(206,70),(189,165),(67,165)],gold);b.box((65,163,191,180),5,ivory)
  b.ell((118,111,138,131),blue)
 elif k=='blocks':
  for x,y,c in [(57,57,gold),(112,57,ivory),(112,112,blue),(167,112,metal),(57,112,'#8DC79E')]:b.box((x,y,x+47,y+47),7,c)
 elif k=='planet':
  b.ell((70,57,186,173),blue,ivory,5);b.arc((45,81,211,150),185,355,ivory,10);b.arc((45,81,211,150),5,175,gold,10);star(b,194,50,13,ivory,4)
 elif k=='ball':
  b.ell((58,45,198,185),ivory,metal,4);b.poly([(128,86),(151,104),(143,132),(113,132),(105,104)],ink)
  for p in [[(128,86),(128,52)],[(151,104),(186,85)],[(143,132),(162,166)],[(113,132),(95,165)],[(105,104),(70,85)]]:b.line(p,ink,6)
 elif k=='crest':
  shield(b);b.poly([(128,63),(139,110),(130,160),(119,160),(120,110)],metal);b.line([(102,137),(153,137)],gold,9)
 elif k=='mask':
  b.poly([(55,62),(128,47),(201,62),(189,138),(128,184),(67,138)],ivory);b.ell((76,91,111,111),ink);b.ell((145,91,180,111),ink);b.arc((104,112,152,158),15,165,blue,7)
 elif k=='chip':
  b.box((75,64,181,170),12,ivory)
  for a in (90,115,140,165):b.line([(a,49),(a,64)],metal,6);b.line([(a,170),(a,188)],metal,6);b.line([(57,a),(75,a)],metal,6);b.line([(181,a),(199,a)],metal,6)
  b.box((89,78,167,156),7,ink);b.line([(103,118),(119,103),(137,129),(153,111)],gold,6)
 elif k=='drop':
  b.poly([(128,42),(172,111),(184,137),(173,165),(128,190),(84,165),(72,137),(84,111)],ivory);b.ell((109,124,163,168),blue);b.ell((119,129,134,141),metal)
 elif k=='terminal':
  b.box((47,54,209,175),14,metal);b.box((57,65,199,164),8,ink);b.line([(78,87),(110,112),(78,137)],'#A1D9A2',9);b.line([(124,137),(176,137)],'#A1D9A2',9)
 elif k=='download':
  bag(b);b.line([(128,93),(128,149)],blue,12);b.poly([(97,133),(159,133),(128,163)],blue)
 elif k=='zip':
  doc(b)
  for y in range(68,141,12):b.box((119+(y//12%2)*5,y,135+(y//12%2)*5,y+9),2,ink)
  b.box((115,142,146,164),5,blue)
 elif k=='folder':
  b.box((50,69,206,173),12,metal);b.box((50,58,114,82),9,ivory);b.box((50,82,206,173),12,gold)
  b.line([(63,93),(192,93)],ivory,5)
 elif k=='gear':
  for i in range(8):
   a=i*math.pi/4;x=128+64*math.cos(a);y=116+64*math.sin(a);b.box((x-11,y-11,x+11,y+11),4,ivory)
  b.ell((67,55,189,177),ivory);b.ell((99,87,157,145),ink);b.ell((111,99,145,133),blue)
 elif k=='mail':
  b.box((43,65,213,165),14,ivory);b.line([(53,77),(128,130),(203,77)],blue,8)
 elif k=='transfer':
  b.line([(57,91),(189,91)],ivory,10);b.poly([(173,68),(205,91),(173,114)],ivory)
  b.line([(199,145),(67,145)],metal,10);b.poly([(83,122),(51,145),(83,168)],metal)
 elif k=='remote':
  b.box((86,40,170,188),20,ivory);b.ell((115,54,141,80),'#D66465');b.ell((104,94,152,142),ink);b.ell((118,108,138,128),blue)
  for x in (108,148):b.ell((x-7,154,x+7,168),metal)
 elif k=='sun':
  for i in range(8):
   a=i*math.pi/4;b.line([(128+52*math.cos(a),112+52*math.sin(a)),(128+72*math.cos(a),112+72*math.sin(a))],gold,9)
  b.ell((84,68,172,156),gold,ivory,5);b.ell((102,83,129,103),ivory)
 elif k=='calc':
  b.box((78,45,178,185),12,ivory);b.box((88,59,168,85),4,ink)
  for y in (98,124,150):
   for x in (93,121,149):b.box((x,y,x+19,y+18),4,blue if x!=149 else gold)
 elif k=='clock':
  b.ell((58,45,198,185),ivory,metal,7)
  for i in range(12):
   a=i*math.pi/6;b.line([(128+54*math.sin(a),115-54*math.cos(a)),(128+60*math.sin(a),115-60*math.cos(a))],ink,3)
  b.line([(128,115),(102,88)],ink,7);b.line([(128,115),(158,78)],ink,5);b.ell((123,110,133,120),ink)
 elif k=='calendar':
  b.box((57,54,199,179),13,ivory);b.box((57,54,199,88),10,'#BB5761');b.text(128,133,'17',52,ink)
  for x in (92,164):b.line([(x,43),(x,66)],metal,8)
 elif k=='controller':controller(b)
 elif k=='heart':
  b.ell((61,55,134,130),ivory);b.ell((122,55,195,130),ivory);b.poly([(62,106),(128,183),(194,106)],ivory);b.line([(79,117),(105,117),(119,93),(135,142),(148,117),(178,117)],'#C96976',7)
 else:raise ValueError(k)
# More retro: deep base gradients, radial colored reflected light, diagonal fine grain and broad top glass reflection.
Y,X=np.mgrid[0:W,0:W]; yf=Y/(W-1);xf=X/(W-1)
mask4=Image.new('L',(W,W));ImageDraw.Draw(mask4).rounded_rectangle(xy((5,5,251,251)),radius=round(246*.23*K),fill=255)
def tile(top,bottom):
 a=np.array(rgba(top));z=np.array(rgba(bottom))
 t=yf[:,:,None];out=a*(1-t)+z*t
 shine=28*np.exp(-((xf-.31)**2/.18+(yf-.06)**2/.13))
 sheen=30*np.exp(-((yf-.14)/.24)**2)*np.maximum(0,1-((xf-.43)/.82)**2)
 texture=3*np.sin((xf+yf)*np.pi*60)
 vignette=-21*((xf-.5)**2+(yf-.48)**2)
 out=np.uint8(np.clip(out+(shine+sheen+texture+vignette)[:,:,None],0,255))
 im=Image.fromarray(out,'RGB').convert('RGBA');im.putalpha(mask4)
 # Curved glass cap reminiscent of early 2010s glossy icons, a thin bevel and lower shadow.
 glass=Image.new('RGBA',(W,W));d=ImageDraw.Draw(glass)
 d.ellipse(xy((-40,-139,296,132)),fill=(255,255,255,38))
 glass=glass.filter(ImageFilter.GaussianBlur(1.1*K));glass.putalpha(ImageChops.multiply(glass.getchannel('A'),mask4));im.alpha_composite(glass)
 rim=Image.new('RGBA',(W,W));rd=ImageDraw.Draw(rim)
 rd.rounded_rectangle(xy((7,7,249,249)),radius=round(56*K),outline=(255,255,255,102),width=2*K)
 rd.rounded_rectangle(xy((10,10,246,246)),radius=round(54*K),outline=(0,0,0,42),width=K)
 rim.putalpha(ImageChops.multiply(rim.getchannel('A'),mask4));im.alpha_composite(rim);return im
def compose(top,bottom,motif,badge):
 im=tile(top,bottom); brush=Brush();draw(brush,motif)
 # Use original symbol depth: soft drop shadow, slightly cool lower metal shading, and crisp luminous upper rim.
 layer=brush.im; shadow=Image.new('RGBA',(W,W));shadow.putalpha(layer.getchannel('A').filter(ImageFilter.GaussianBlur(3*K)).point(lambda a:round(a*.57)));im.alpha_composite(shadow,(0,4*K))
 highlight=Image.new('RGBA',(W,W),(255,255,255,0));highlight.putalpha(layer.getchannel('A').point(lambda a:round(a*.22)));im.alpha_composite(highlight,(0,-1*K))
 im.alpha_composite(layer)
 # Embedded translucent name monogram is unique when multiple apps share semantic iconography.
 badge_layer=Brush()
 badge_layer.box((69,198,187,230),12,(13,22,37,126),(255,255,255,63),1)
 size=18 if len(badge)<=4 else 14
 badge_layer.text(128,214,badge,size,'#F9F7F1')
 im.alpha_composite(badge_layer.im);im.putalpha(mask4)
 return im.resize((N,N),Image.Resampling.LANCZOS)
def slug(s):
 x=unicodedata.normalize('NFKD',s).encode('ascii','ignore').decode().lower()
 return re.sub('[^a-z0-9]+','_',x).strip('_')
catalog=json.loads((BASE/'assets/catalog.json').read_text());groups=set()
rows=[]
for line in (ROOT/'tools/global-apps.tsv').read_text().splitlines():
 if not line or line.startswith('#'):continue
 group,label,pkgs,motif,top,bottom,badge=line.split('|'); groups.add(group);rows.append((group,label,pkgs,motif,top,bottom,badge))
catalog=[i for i in catalog if i['category'] not in groups]; mapping=[];seen_ids=set()
for group,label,pkgs,motif,top,bottom,badge in rows:
 id='ic_global_'+slug(group)+'_'+(slug(label) or pkgs.split(',')[0].replace('.','_').lower())
 if id in seen_ids:id+='_'+hashlib.sha1(pkgs.encode()).hexdigest()[:8]
 seen_ids.add(id); (D/(id+'.webp')).unlink(missing_ok=True); compose(top,bottom,motif,badge).save(D/(id+'.png'),optimize=True)
 catalog.append(dict(name=id,stem=label,label=label,category=group,source='Original Nexus 1.3 glossy illustration',original_size=[N,N],normalized_size=[N,N],packages=pkgs))
 for pkg in pkgs.split(','):
  # activity candidates not claimed as verified; known exact aliases are appended from reference later.
  classes='.MainActivity,.ui.MainActivity,.SplashActivity,.activity.MainActivity,.activities.MainActivity,.LauncherActivity'
  if pkg in ('com.mysamantel','com.samantel.my'):classes+=',.Main,.ui.SplashActivity,.activity.SplashActivity,.activities.SplashActivity'
  mapping.append(f'{label}|{group}|{pkg}|{classes}')
(BASE/'assets/catalog.json').write_text(json.dumps(catalog,ensure_ascii=False,separators=(',',':')))
# Rebuild gallery list without duplicate source names. Preserve prior categories order.
root=ET.Element('resources')
for cat in dict.fromkeys(i['category'] for i in catalog):
 ET.SubElement(root,'category',title=cat)
 for i in catalog:
  if i['category']==cat:ET.SubElement(root,'item',drawable=i['name'])
ET.indent(root)
for p in [BASE/'res/xml/drawable.xml',BASE/'assets/drawable.xml']:ET.ElementTree(root).write(p,encoding='utf-8',xml_declaration=True)
p=ROOT/'tools/mapping.tsv'
prev=[l for l in p.read_text().splitlines() if l.startswith('#') or not l or l.split('|')[1] not in groups]
old_packages={l.split('|')[2] for l in prev if l and not l.startswith('#')}
p.write_text('\n'.join(prev+[l for l in mapping if l.split('|')[2] not in old_packages])+'\n')
print('Generated',len(rows),'new glossy designs;',len(catalog),'gallery variants')
