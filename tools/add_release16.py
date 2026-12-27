"""Generate new, original retro icon drawings and merge only Release 1.6 mappings.
The Lawnicons input is used for component IDs only; no third-party art is copied.
Class candidates for packages without a reference remain provisional until an installed activity is matched.
"""
import json,sys,hashlib,colorsys,re,xml.etree.ElementTree as ET
from pathlib import Path
from collections import defaultdict
from retro_brush import *
P=ROOT/'tools/release16.tsv'
def custom(b,k):
 if k=='tie':
  b.poly([(68,54),(114,48),(128,76),(142,48),(188,54),(203,183),(53,183)],'#222a34')
  b.poly([(94,53),(128,80),(162,53),(151,158),(128,184),(105,158)],ivory)
  b.poly([(128,78),(139,91),(132,106),(148,161),(128,182),(108,161),(124,106),(117,91)],'#ba2638')
 elif k=='compass':
  b.ell((52,44,204,196),'#b2a078',ivory,5);b.ell((62,54,194,186),'#233b4b',gold,3)
  for a in range(0,360,45):
   r=math.radians(a);b.line([(128+48*math.cos(r),120+48*math.sin(r)),(128+57*math.cos(r),120+57*math.sin(r))],ivory,4)
  b.poly([(158,75),(138,133),(98,165),(118,107)],'#e15d50')
  b.poly([(98,165),(128,119),(138,133)],metal);b.ell((121,113,135,127),gold)
 elif k=='cavern':
  b.poly([(44,62),(68,47),(92,101),(120,60),(144,108),(170,45),(209,63),(206,185),(45,185)],'#101e36')
  b.poly([(44,185),(70,140),(91,150),(128,116),(166,150),(186,137),(211,185)],'#607894')
  b.ell((104,84,151,131),'#d9f4f8');b.arc((97,77,159,139),15,340,'#7db5d0',3)
  for x,y in [(86,91),(170,112),(63,124),(194,106)]:star(b,x,y,5,ivory,4)
 elif k=='spool':
  b.ell((73,55,183,91),gold,ivory,3);b.box((92,76,164,154),4,'#e05b55')
  for y in range(80,151,9):b.line([(94,y+6),(163,y)],'#ffb0a1',5)
  b.ell((73,140,183,176),gold,ivory,3);b.line([(163,123),(183,112),(194,136),(176,181)],ivory,4)
  b.line([(82,159),(185,59)],metal,6);b.ell((180,48,192,60),gold)
 elif k=='cup':
  b.ell((163,81,209,139),None,ivory,11);b.box((60,65,181,160),24,ivory)
  b.ell((62,55,179,93),'#b45f3d',ivory,5);b.arc((74,81,166,153),10,170,'#b4bbc5',4)
  b.line([(128,57),(149,31)],'#d94b55',12);b.line([(133,51),(141,42)],ivory,5)
  b.ell((55,156,187,174),'#8fabc2',ivory,3)
 elif k in ('city','boulevard','bridge','noir','palm','sunset','mountain'):
  if k in ('palm','sunset'):
   b.ell((72,44,184,156),'#ffbc62');b.box((35,143,221,186),6,'#7a3a43')
   if k=='palm':
    for x in [80,182]:
     b.line([(x,166),(x+8,112),(x+3,84)],'#1d283c',12)
     for dx,dy in [(-40,10),(-27,-22),(15,-30),(39,-4),(28,22)]:
      b.line([(x+3,84),(x+3+dx//2,76+dy//2),(x+3+dx,84+dy)],'#294e54',8)
   else:
    b.poly([(35,166),(79,132),(113,161),(150,119),(221,161),(221,186),(35,186)],'#482e33')
    b.line([(37,175),(215,175)],'#a45b40',5)
  elif k=='mountain':
   b.poly([(39,181),(100,54),(133,116),(163,73),(218,181)],'#a4cde8')
   b.poly([(100,54),(126,106),(113,100),(102,111),(94,98),(85,108)],ivory)
   b.poly([(163,73),(182,112),(163,106),(151,115),(145,110)],ivory)
  else:
   colors=['#34536a','#264156','#607987'] if k!='noir' else ['#26303b','#101720','#49515e']
   b.ell((158,47,197,86),'#d3dee6')
   for j,(x,h,w) in enumerate([(39,71,31),(70,112,37),(110,86,33),(145,132,34),(181,90,35)]):
    b.box((x,180-h,x+w,182),2,colors[j%3])
    for yy in range(186-h,161,13):b.box((x+7,yy,x+12,yy+7),1,'#e8c684')
   if k=='bridge':
    b.line([(38,166),(218,166)],metal,8)
    for x in [80,176]:b.line([(x,166),(x,75)],ivory,8)
    b.arc((80,45,176,154),0,180,gold,5)
   elif k=='boulevard':
    b.poly([(112,145),(144,145),(200,188),(56,188)],'#313942')
    b.line([(128,152),(128,183)],gold,5)
   elif k=='noir':
    for j in range(7):b.line([(49+j*24,49),(39+j*24,75)],'#8595a3',2)
 elif k=='lantern':
  b.arc((95,35,161,100),180,360,metal,8);b.box((76,62,180,185),14,'#613a35',gold,4)
  b.box((89,76,167,168),8,'#ffb65c',ivory,3)
  b.ell((109,93,147,157),'#f0dfab');b.poly([(128,86),(145,126),(128,157),(113,130)],'#fff4bd')
  b.box((73,175,183,189),5,gold)
 elif k=='heart':
  b.ell((55,67,133,145),'#e64952');b.ell((123,67,201,145),'#e64952');b.poly([(55,109),(201,109),(128,188)],'#e64952');b.line([(71,101),(87,82)],'#ffb1b8',6)
 elif k=='pizza':
  b.poly([(128,177),(48,62),(208,62)],'#d38d38');b.arc((45,39,211,91),180,360,gold,16);b.poly([(128,158),(65,71),(191,71)],'#f5cd70')
  for x,y in [(96,84),(149,87),(126,122)]:b.ell((x-11,y-11,x+11,y+11),'#be4146')
 elif k=='tunnel':
  for j in range(5):b.ell((44+j*15,40+j*15,212-j*15,199-j*15),None,ivory if j%2==0 else blue,8)
  b.poly([(123,99),(146,120),(123,143)],gold)
 elif k in ('orbit','ring'):
  b.ell((74,62,182,170),blue,ivory,5);b.arc((39,76,217,155),190,350,ivory,9);b.arc((39,76,217,155),10,170,gold,9);star(b,195,56,13,ivory,4)
 elif k=='moon':
  b.ell((55,46,200,191),ivory);b.ell((94,36,212,159),'#42546d');star(b,183,72,17,gold,4);star(b,202,111,8,metal,4)
 elif k=='comet':
  b.poly([(53,179),(99,89),(160,55),(188,83),(164,135)],blue);b.ell((124,56,192,124),ivory);b.line([(72,165),(119,121)],gold,9)
 elif k=='kite':
  b.poly([(128,43),(205,113),(128,177),(51,113)],ivory);b.poly([(128,43),(205,113),(128,113)],blue);b.line([(128,114),(128,176)],'#5d8ca6',5);b.line([(128,177),(145,187),(157,178)],gold,6)
 elif k=='octo':
  b.ell((67,52,189,147),ivory)
  for i,x in enumerate(range(63,195,32)):b.line([(x+8,123),(x,158),(x+12,184)],ivory,15)
  for x in [105,151]:b.ell((x-8,90,x+8,106),ink)
 elif k=='cherry':
  b.line([(93,125),(123,55),(164,125)],gold,7);b.poly([(123,57),(159,40),(181,57),(151,75)],'#5fa66a')
  b.ell((57,101,128,172),'#dd5364',ivory,3);b.ell((129,101,200,172),'#c94157',ivory,3)
 elif k in ('fork','arrow','cross','plus','bolt','speed','wind'):
  if k=='fork':
   b.line([(128,181),(128,112),(81,62)],ivory,16);b.line([(128,112),(179,62)],ivory,16)
   for x in (81,179):b.ell((x-13,49,x+13,75),gold)
  elif k=='arrow':b.poly([(67,127),(143,50),(143,87),(198,87),(198,140),(143,140),(143,181)],ivory)
  elif k=='cross':b.line([(76,65),(180,170)],ivory,23);b.line([(180,65),(76,170)],gold,23)
  elif k=='plus':b.line([(128,63),(128,177)],ivory,25);b.line([(70,120),(186,120)],ivory,25)
  elif k=='bolt':b.poly([(141,39),(75,127),(119,127),(107,190),(183,98),(137,98)],gold)
  elif k=='speed':
   b.arc((52,50,204,201),190,350,ivory,13);b.line([(128,125),(177,73)],gold,10);b.ell((116,113,140,137),metal)
   for y in (144,163,182):b.line([(65,y),(178-y//5,y)],blue,5)
  else:
   for j,y in enumerate((82,116,150)):b.line([(53,y),(145+j*7,y)],ivory,10);b.arc((128+j*7,y-42,182+j*7,y),180,360,gold,10)
 elif k=='envelope':
  b.box((48,64,208,174),14,ivory);b.line([(50,70),(128,128),(206,70)],blue,7)
 elif k=='code':
  b.box((43,58,213,181),14,'#18283c',metal,5);b.line([(100,84),(69,119),(100,152)],ivory,8);b.line([(155,84),(187,119),(155,152)],ivory,8);b.line([(141,78),(115,164)],gold,7)
 elif k=='gem':
  b.poly([(87,49),(169,49),(209,99),(128,190),(47,99)],ivory);b.poly([(87,49),(120,99),(47,99)],blue);b.poly([(169,49),(138,99),(209,99)],blue);b.poly([(47,99),(120,99),(128,190)],'#7790a3');b.poly([(138,99),(209,99),(128,190)],gold)
 elif k in ('wave','graph','network'):
  if k=='wave':
   p=[(50+i*3,118+36*math.sin(i/26*math.pi)) for i in range(53)];b.line(p,ivory,13)
   b.line([(50,177),(206,177)],gold,5)
  else:
   nodes=[(62,67),(183,62),(128,118),(62,172),(192,171)]
   for x,y in nodes:b.line([(x,y),(128,118)],ivory,6)
   for x,y in nodes:b.ell((x-15,y-15,x+15,y+15),gold if x==128 else blue,ivory,4)
 elif k=='spark':
  star(b,128,115,72,ivory,4);star(b,184,63,22,gold,4)
 elif k=='cat':
  # Original abstract origami animal, no copied app logo.
  b.poly([(52,53),(105,78),(151,78),(203,53),(193,151),(128,185),(64,151)],ivory)
  b.poly([(52,53),(96,83),(73,103)],blue);b.poly([(203,53),(160,83),(183,103)],blue)
  for x in (98,158):b.ell((x-9,112,x+9,130),ink)
  b.poly([(119,142),(137,142),(128,151)],gold)
 elif k=='layers':
  for dy,c in [(42,metal),(21,blue),(0,ivory)]:b.poly([(128,46+dy),(203,85+dy),(128,124+dy),(53,85+dy)],c)
 elif k=='dove':
  b.poly([(49,62),(111,105),(128,83),(191,51),(180,109),(156,145),(118,175),(55,167),(96,133)],ivory);b.ell((155,94,163,102),ink)
 elif k=='link':
  b.arc((48,66,142,146),45,315,ivory,14);b.arc((114,94,208,174),225,495,gold,14);b.line([(101,134),(155,106)],metal,9)
 elif k=='cloud':
  b.ell((46,92,139,172),ivory);b.ell((83,51,172,140),ivory);b.ell((133,84,211,172),ivory);b.box((74,110,193,172),18,ivory);b.line([(75,148),(174,148)],blue,8)
 elif k=='key':
  b.ell((49,57,139,147),None,gold,16);b.line([(128,132),(198,181)],gold,17);b.line([(174,162),(190,144)],ivory,9)
 elif k=='ghost':
  b.ell((61,47,195,167),ivory);b.poly([(61,115),(195,115),(195,188),(163,166),(128,188),(95,166),(61,188)],ivory);b.ell((93,91,114,114),ink);b.ell((142,91,163,114),ink)
 elif k=='finger':
  for j in range(5):b.arc((54+j*12,43+j*12,202-j*12,190-j*9),190,355,ivory,6)
  b.line([(128,114),(128,172)],gold,7)
 elif k=='melon':
  b.ell((55,49,201,192),'#3a8b5c',ivory,4);b.arc((61,57,190,181),75,285,'#94bf72',10);b.ell((106,83,195,171),'#e27b80',gold,3)
  for x,y in [(130,118),(164,131),(146,151)]:b.ell((x-3,y-5,x+3,y+5),ink)
 elif k=='onion':
  b.ell((59,74,197,190),'#cfc4e8',ivory,4);b.poly([(85,88),(128,41),(168,89)],ivory);b.arc((86,75,171,187),80,280,'#7f70b6',6);b.arc((106,73,150,187),80,280,'#7f70b6',5)
 elif k=='filter':
  b.poly([(45,58),(211,58),(155,121),(155,175),(102,192),(102,121)],ivory);b.line([(62,83),(194,83)],blue,7)
 elif k=='hex':
  b.poly([(128,44),(198,84),(198,162),(128,202),(58,162),(58,84)],gold);b.poly([(128,64),(180,95),(180,150),(128,181),(76,150),(76,95)],'#8b6538');star(b,128,123,40,ivory,6)
 else:draw(b,k)

pal=[('4B86C4','132C59'),('5E9EAF','204550'),('7A72B6','32264F'),('CE6D62','602333'),('9A895F','3E352B'),('55A382','224D45'),('65849D','253247'),('CE944F','623522'),('A36F9D','512754'),('577087','15293A'),('6C9FBF','224065'),('B97857','512D32')]
gamepal=[('9D5A56','262432'),('68826E','182F30'),('647DA1','152039'),('BA6269','40233B'),('AF8150','4C3134'),('70849E','25334B'),('C278A0','51234D'),('6D9A73','20382F'),('54778F','253547'),('BA7356','5C2939'),('91A2B6','25394B'),('D798B2','583659'),('9DBE78','364831'),('63727F','17202B'),('7A8F9D','3E4650'),('BE7957','571E2B'),('665D84','2A223C'),('D9A76D','6A3928')]
def render(group,name,motif,badge,idx):
 top,bottom=gamepal[idx%len(gamepal)] if group=='Game ports' else pal[int(hashlib.sha256(name.encode()).hexdigest()[:8],16)%len(pal)]
 im=tile(top,bottom);b=Brush();custom(b,motif);layer=b.im
 # Metallic emboss with full-color symbol, cast shadow and soft inner gloss; no existing artwork.
 sh=Image.new('RGBA',(W,W));sh.putalpha(layer.getchannel('A').filter(ImageFilter.GaussianBlur(3*K)).point(lambda a:int(a*.68)));im.alpha_composite(sh,(0,5*K))
 im.alpha_composite(layer)
 gloss=Image.new('RGBA',(W,W));gloss.putalpha(layer.getchannel('A').point(lambda a:int(a*.10)))
 im.alpha_composite(gloss,(0,-K))
 plate=Brush();size=18 if len(badge)<=5 else 15; width=max(96,min(178,24+len(badge)*11))
 plate.box((128-width/2,199,128+width/2,232),10,(9,16,27,178),(231,238,244,99),1);plate.text(128,215,badge,size,ivory)
 im.alpha_composite(plate.im);im.putalpha(mask4)
 # Optimize original pixels at creation: 6-bit RGB quantization (maximum 3 levels
 # difference), keep full-resolution alpha, then lossless WebP encoding.
 pixels=np.array(im.resize((N,N),Image.Resampling.LANCZOS))
 pixels[:,:,:3]=np.clip(np.rint(pixels[:,:,:3].astype(np.float32)/4)*4,0,255).astype(np.uint8)
 return Image.fromarray(pixels,'RGBA')
def class_candidates(group,p):
 base=['.MainActivity','.ui.MainActivity','.activity.MainActivity','.SplashActivity','.LauncherActivity']
 if group=='Game ports':
  base+=['.GameActivity','com.unity3d.player.UnityPlayerActivity','com.unity3d.player.UnityPlayerGameActivity','com.epicgames.ue4.GameActivity','com.epicgames.unreal.GameActivity','org.libsdl.app.SDLActivity']
  base += {'com.rockstargames.gtalcs':['.GTALCS'], 'com.rockstargames.gtactw':['.GTACTW'], 'com.rockstar.maxpayne':['.MaxPayne','.MAXPAYNE'], 'com.rockstargames.bully':['.Bully','.BULLY']}.get(p,[])
 if group=='Telegram clients':
  base+=['org.telegram.ui.LaunchActivity','org.telegram.messenger.DefaultIcon','org.telegram.messenger.AquaIcon','org.telegram.messenger.PremiumIcon',p+'.DefaultIcon']
 return ','.join(dict.fromkeys(base))

catalog=json.loads((BASE/'assets/catalog.json').read_text());catalog=[i for i in catalog if not i['name'].startswith('ic_r16_')]
existing={x['name'] for x in catalog}; mapping_path=ROOT/'tools/mapping.tsv'
rows=[x for x in P.read_text().splitlines() if x and not x.startswith('#')]
ref=defaultdict(set)
for e in ET.parse(sys.argv[1]).getroot().iter('item'):
 c=e.get('component','')
 if c.startswith('ComponentInfo{') and '/' in c:
  p,a=c[14:-1].split('/',1);ref[p].add(a)
# Preserve previous mappings except four clients that get dedicated designs.
newpkgs={p for line in rows for p in line.split('|')[2].split(',') if p}
prior=[l for l in mapping_path.read_text().splitlines() if not l or l.startswith('#') or l.split('|')[2] not in newpkgs]
existing_pkgs={l.split('|')[2] for l in prior if l and not l.startswith('#')}
manual=[];unverified=[];extra=[];verified_refs=[];idx=0
for line in rows:
 group,name,pkgs,motif,badge=line.split('|')
 id='ic_r16_'+slug(group)+'_'+slug(name)
 assert id not in existing,id
 existing.add(id)
 out=D/(id+'.webp');render(group,name,motif,badge,idx).save(out,'WEBP',lossless=True,method=6,exact=True)
 idx+=1
 catalog.append(dict(name=id,label=name,stem=name,category=group,source='Original Nexus 1.6 glossy illustration',original_size=[N,N],normalized_size=[N,N],packages=pkgs))
 if not pkgs:manual.append(name)
 for p in filter(None,pkgs.split(',')):
  assert p not in existing_pkgs,p;existing_pkgs.add(p)
  acts=sorted(ref.get(p,[]))
  if not acts:
   # Conservative, documented class candidates for confirmed package IDs.
   # The launcher checks complete components. Unmatched candidates remain suggested, not mapped.
   unverified.append((name,p))
   classes=class_candidates(group,p)
  else:
   classes=','.join(acts)
   verified_refs.extend((p,a) for a in acts)
  extra.append(f'{name}|{group}|{p}|{classes}')
mapping_path.write_text('\n'.join(prior+extra)+'\n')
# Filter references only to exact matching packages, preserve all original entries.
rpath=ROOT/'tools/component-reference.tsv'
old=rpath.read_text().splitlines()
rpath.write_text('\n'.join(dict.fromkeys(old+[f'{p}|{a}' for p,a in verified_refs]))+'\n')
(BASE/'assets/catalog.json').write_text(json.dumps(catalog,ensure_ascii=False,separators=(',',':')))
root=ET.Element('resources')
for cat in dict.fromkeys(i['category'] for i in catalog):
 ET.SubElement(root,'category',title=cat)
 for i in catalog:
  if i['category']==cat:ET.SubElement(root,'item',drawable=i['name'])
ET.indent(root)
for p in [BASE/'res/xml/drawable.xml',BASE/'assets/drawable.xml']:ET.ElementTree(root).write(p,encoding='utf-8',xml_declaration=True)
(ROOT/'tools/release16-pending.tsv').write_text('# Manual only\n'+'\n'.join(manual)+'\n# Package candidates with provisional launcher activity patterns\n'+'\n'.join('|'.join(x) for x in unverified)+'\n')
print(f'{idx} new original artworks, {len(catalog)} total; {len(manual)} manual artwork, {len(unverified)} package-only candidates; {len(verified_refs)} new component reference entries.')
