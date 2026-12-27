"""Original, hand-drawn monochrome system glyphs (no external vendor artwork)."""
from pathlib import Path
from PIL import Image,ImageDraw
import json,math,re
root=Path(__file__).resolve().parents[1]/'app/src/main'
d=root/'res/drawable-nodpi'
catalog=json.loads((root/'assets/catalog.json').read_text())
# coordinate system 256x256; supersample for clean line work.
W=3
def glyph(key):
 a=Image.new('RGBA',(256*W,256*W))
 p=ImageDraw.Draw(a)
 ink=(240,240,240,255); bg=(20,20,20,255)
 def box(v):return tuple(round(n*W) for n in v)
 def line(pts,w=10,fill=ink):p.line([box(pt) for pt in pts],fill=fill,width=w*W,joint='curve')
 def r(v,r=12,w=10,fill=None):p.rounded_rectangle(box(v),radius=r*W,outline=ink if w else None,width=w*W,fill=fill)
 def e(v,w=10,fill=None):p.ellipse(box(v),outline=ink if w else None,width=w*W,fill=fill)
 def poly(pts,fill=ink):p.polygon([box(x) for x in pts],fill=fill)
 def arc(v,start,end,w=10):p.arc(box(v),start,end,fill=ink,width=w*W)
 p.ellipse(box((8,8,247,247)),fill=bg)
 if key=='phone':
  line([(79,77),(83,106),(113,150),(150,177),(178,179)],20)
  r((70,64,98,105),10,0,ink);r((155,159,190,185),10,0,ink)
 elif key=='messages':
  r((54,72,202,169),42,10);poly([(83,160),(72,190),(121,167)])
  for x in (95,128,161):e((x-6,115,x+6,127),0,ink)
 elif key=='camera':
  r((56,86,200,177),17,10);poly([(85,87),(98,70),(158,70),(171,87)])
  e((96,98,160,162),9);e((174,98,185,109),0,ink)
 elif key=='settings':
  for angle in range(0,360,45):
   t=math.radians(angle);line([(128+55*math.cos(t),128+55*math.sin(t)),(128+78*math.cos(t),128+78*math.sin(t))],18)
  e((72,72,184,184),12);e((106,106,150,150),9)
 elif key=='contacts':
  e((101,61,155,115),0,ink);r((76,129,180,191),31,0,ink)
 elif key=='calendar':
  r((62,74,194,191),12,10);line([(62,110),(194,110)],9)
  for x in (95,161):line([(x,62),(x,90)],11)
  for y in (135,160):
   for x in (96,128,160):e((x-5,y-5,x+5,y+5),0,ink)
 elif key=='clock':
  e((55,55,201,201),10);line([(128,81),(128,128),(162,149)],11);e((121,121,135,135),0,ink)
 elif key=='calculator':
  r((76,52,180,204),14,10);r((91,69,165,104),6,0,ink)
  for x in (101,128,155):
   for y in (127,153,179):e((x-5,y-5,x+5,y+5),0,ink)
 elif key=='mail':
  r((57,81,199,175),12,10);line([(62,89),(128,140),(194,89)],9)
 elif key=='photos':
  r((58,59,198,197),15,9);e((81,80,110,109),0,ink);line([(65,172),(111,125),(142,153),(176,112),(192,130)],11)
 elif key=='music':
  line([(108,81),(108,166)],14);line([(108,84),(169,67),(169,148)],14);line([(108,101),(169,84)],12)
  e((76,155,115,189),0,ink);e((137,136,176,171),0,ink)
 elif key=='compass':
  e((53,53,203,203),10);poly([(163,91),(145,145),(93,166),(112,111)]);e((122,122,134,134),0,bg)
 elif key=='browser':
  e((54,54,202,202),10);e((92,54,164,202),8);line([(57,128),(199,128)],9);arc((55,90,201,165),0,180,7);arc((55,90,201,165),180,360,7)
 elif key=='folder':
  poly([(54,84),(107,84),(121,100),(202,100),(202,181),(54,181)]);line([(65,112),(190,112)],6,bg)
 elif key=='weather':
  e((68,62,129,123),9);r((66,112,190,176),31,0,ink);e((104,86,168,155),0,ink)
 elif key=='notes':
  r((77,55,179,201),10,10)
  for y in (92,124,156):line([(96,y),(159,y)],9)
 elif key=='video':
  r((58,75,198,181),16,10);poly([(110,100),(110,156),(158,128)])
 elif key=='recorder':
  for i,h in enumerate([24,57,107,74,136,55,88,43,23]):line([(64+i*16,128-h/2),(64+i*16,128+h/2)],7)
 elif key=='store':
  r((63,95,193,192),13,10);arc((99,57,157,126),180,360,10)
 elif key=='security':
  poly([(128,56),(190,82),(184,142),(164,176),(128,200),(92,176),(72,142),(66,82)]);line([(99,128),(119,147),(162,103)],12,bg)
 elif key=='cloud':
  e((63,112,136,176),0,ink);e((101,78,171,158),0,ink);r((70,120,198,176),26,0,ink)
 elif key=='remote':
  r((91,54,165,202),24,10);e((117,76,139,98),0,ink);e((111,113,145,147),7)
  for x in (115,141):e((x-4,164,x+4,172),0,ink)
 return a.resize((256,256),Image.Resampling.LANCZOS)
aliases={'phone':'phone','contacts':'contacts','messages':'messages','camera':'camera','settings':'settings','calendar':'calendar','clock':'clock','calculator':'calculator','mail':'mail','photos':'photos','gallery':'photos','music':'music','compass':'compass','browser':'browser','safari':'browser','file manager':'folder','files':'folder','weather':'weather','notes':'notes','video':'video','videos':'video','voice memos':'recorder','sound recorder':'recorder','app store':'store','theme store':'store','themes':'store','security':'security','cloud':'cloud','remote':'remote'}
count=0
for item in catalog:
 label=item['label'].lower().split(' ·')[0]
 label=re.sub(r'^(mi|oppo|nothing|samsung|google|oneplus) ','',label)
 key=aliases.get(label)
 if key:
  glyph(key).save(d/('eramono_'+item['name']+'.webp'),quality=90,method=3)
  count+=1
print('Original flat monochrome glyphs:',count)
meta=root/'assets/new_styles.json'
m=json.loads(meta.read_text());m['mono_flat_symbols']=count;meta.write_text(json.dumps(m,indent=2))
