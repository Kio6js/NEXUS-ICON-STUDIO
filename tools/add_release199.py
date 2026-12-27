"""Generate 129 new independent retro app illustrations; retain previous art/mappings.
Historical component references are candidates, not verified on current firmware.
"""
from retro_brush import *
from collections import defaultdict
from retro_motifs import custom
import colorsys
catfile=BASE/'assets/catalog.json';cat=json.loads(catfile.read_text());import sys
redraw='--redraw' in sys.argv
assert len(cat)==(1200 if redraw else 1071)
pkfile=BASE/'assets/packages.json';packages=json.loads(pkfile.read_text())
r=ET.parse(BASE/'assets/appfilter.xml').getroot()
old={x.get('component') for x in r if x.tag=='item'}
ref=defaultdict(list)
for row in (ROOT/'tools/release199-public-components.tsv').read_text().splitlines():
 if not row.strip():continue
 pkg,act=row.split('|')
 if any(s in act for s in ('Onboarding','AdFlex','flashtest','ScreenSlidePager','AlexaWebApp','InspirationActivity','com.amazon.mShop')):continue
 ref[pkg].append(act)
spec=[x.split('|') for x in (ROOT/'tools/release199-selected.tsv').read_text().splitlines()]
assert len(spec)==129
def art(label,motif,badge,i):
 h=(int(hashlib.sha256(label.encode()).hexdigest()[:8],16)%360)/360
 def col(s,v):return ''.join(f'{round(x*255):02X}' for x in colorsys.hsv_to_rgb(h,s,v))
 # Unique palette, luminous classic bezel, layered semantic artwork and small nameplate.
 im=tile(col(.48,.78),col(.64,.30))
 b=Brush()
 styles={
   'PPSSPP Gold':'handheld','RetroArch Plus':'cabinet','ePSXe':'controller','FPse':'disc','Redream':'orbit',
   'Mindustry':'gear','Unciv':'globe','Shattered Pixel Dungeon':'lantern','Cataclysm DDA':'cavern',
   'The Battle of Polytopia':'mountain','Mini Metro':'network','Super Hexagon':'hex','Threes!':'blocks',
   'Baba Is You':'kite','GRIS':'mountain','Gorogoa':'layers','Donut County':'ring','Florence':'heart',
   'Monument Valley 2':'castle','The Room: Old Sins':'key','The House of Da Vinci':'gem','The House of Da Vinci 2':'compass',
   'Botanicula':'leaf','Machinarium':'gear','Samorost 3':'moon','CHUCHEL':'comet','Reigns: Her Majesty':'gem',
   'Reigns: Game of Thrones':'crest','Kingdom Two Crowns':'crown','Bad North':'helmet','Kingdom Rush Frontiers':'tower',
   'Microsoft Lists':'check','Microsoft Remote Desktop':'monitor','Microsoft SwiftKey Beta':'keyboard','Microsoft Power BI':'graph',
   'Microsoft Whiteboard':'board','Firefox Focus':'spark','Firefox Klar':'moon','DuckDuckGo':'compass',
   'Brave Beta':'shield','Brave Nightly':'moon','Bitwarden Authenticator':'key','Ente Auth':'finger','2FAS Auth':'lock',
   'Proton Pass':'key','Proton Drive':'cloud','Proton Calendar':'calendar','Standard Notes':'doc',
   'Notesnook':'book','Joplin':'doc','Obsidian':'gem','Logseq':'network','AnkiDroid':'card',
   'Mimo':'code','Sololearn':'code','Dcoder':'terminal','Code Editor':'doc','ConnectBot':'link','JuiceSSH':'bolt','Hacker\'s Keyboard':'keyboard',
   'Ampere':'bolt','Castro':'chip','MiXplorer Silver':'folder','FX File Explorer':'grid','RAR':'zip',
   'Syncthing-Fork':'transfer','Fing':'network','Sony Creators App':'camera','Sony Sound Connect':'headphones',
   'Sony Imaging Edge Mobile':'lens','Sony Music Center':'wave','Camera FV-5':'camera','ProShot':'lens',
   'Filmora':'film','KineMaster':'splice','Alight Motion':'orbit','Polish':'spark','PhotoRoom':'grid',
   'ibis Paint X':'brush','Infinite Painter':'palette','Sketchbook':'pencil','Krita':'brush',
   'FL Studio Mobile':'keyboard','BandLab':'wave','Koala Sampler':'pads','Musicolet':'notes','AIMP':'disc',
   'USB Audio Player PRO':'headphones','Symfonium':'notes','Plexamp':'wave','AntennaPod':'microphone','Podcast Addict':'headphones',
   'Google One':'cloud','Google Arts & Culture':'galleryart','Google Fit':'heart','Google Opinion Rewards':'check',
   'Google Go':'search','Microsoft Family Safety':'home','Amazon Alexa':'wave','Amazon Photos':'galleryart',
   'Vivaldi Snapshot':'compass','Samsung Internet Beta':'planet','Samsung Global Goals':'globe',
   'LG ThinQ':'remote','Nothing Community':'twochat','Xiaomi Home':'home','Zepp Life':'clock','Mi Fitness':'heart',
   'Huawei Health':'heart','Huawei AI Life':'network','Garmin Connect':'compass','Fitbit':'wave',
   'Strava':'mountain','Nike Run Club':'speed','Adidas Running':'wind','MyFitnessPal':'food','YAZIO':'leaf',
   'Komoot':'mountain','AllTrails':'compass'
 }
 k=styles.get(label,motif)
 if k=='handheld':
  b.box((42,66,214,174),27,metal,ivory,4);b.box((84,80,172,160),8,ink);b.box((94,90,162,150),5,'#48899e')
  b.line([(50,119),(74,119)],ink,8);b.line([(62,107),(62,131)],ink,8);b.ell((183,101,197,115),gold);b.ell((195,121,207,133),blue)
 elif k=='cabinet':
  b.poly([(78,45),(178,45),(194,173),(62,173)],ink);b.box((84,58,172,124),5,metal);b.box((94,68,162,114),4,'#23627d');b.line([(51,180),(205,180)],ivory,11);b.ell((93,134,112,153),gold);b.ell((151,139,167,155),blue)
 elif k=='disc':
  b.ell((60,44,196,180),metal,ivory,5);b.ell((74,58,182,166),ink);b.arc((82,66,174,158),18,240,blue,8);b.ell((104,88,152,136),gold);b.ell((121,105,135,119),ink)
 elif k=='tower':
  b.box((79,70,177,177),5,metal);b.poly([(74,70),(74,48),(94,48),(94,60),(118,60),(118,48),(138,48),(138,60),(162,60),(162,48),(182,48),(182,70)],ivory);b.box((109,130,147,177),14,ink);b.box((119,92,137,111),3,ink)
 elif k=='monitor':
  b.box((45,54,211,154),12,metal,ivory,4);b.box((58,67,198,140),7,ink);b.line([(92,162),(164,162)],gold,6);b.line([(128,151),(128,180)],ivory,10);b.line([(82,180),(174,180)],ivory,9)
 elif k=='keyboard':
  b.box((42,70,214,164),12,metal,ivory,4)
  for y in range(84,131,18):
   for x in range(54,202,25):b.box((x,y,x+19,y+13),2,ink)
  b.box((80,139,176,154),4,ink)
 elif k=='board':
  b.box((46,54,210,167),11,ivory,metal,4);b.line([(68,142),(111,86),(147,134),(185,83)],blue,8);b.ell((63,135,78,150),gold)
 elif k=='headphones':
  b.arc((58,43,198,166),180,360,metal,14);b.box((58,103,88,170),11,ivory);b.box((168,103,198,170),11,ivory);b.line([(178,163),(163,180),(137,180)],gold,5)
 elif k=='lens':
  b.ell((55,47,201,193),metal,ivory,5);b.ell((69,61,187,179),ink);b.ell((86,78,170,162),'#315773',blue,5);b.ell((108,98,148,138),'#182c46');b.ell((111,99,126,113),ivory)
 elif k=='splice':
  b.box((52,58,204,176),10,ink,metal,4);b.line([(62,92),(194,92)],gold,8);b.line([(62,142),(194,142)],blue,8);b.poly([(99,108),(99,127),(126,117)],ivory);b.poly([(138,108),(138,127),(165,117)],ivory)
 elif k=='palette':
  b.ell((53,47,200,183),ivory);b.ell((145,118,184,158),ink)
  for x,y,c in [(88,83,'#d75c62'),(129,75,gold),(166,91,blue),(83,137,'#509b7c')]:b.ell((x-13,y-13,x+13,y+13),c)
 elif k=='pencil':
  b.poly([(65,155),(158,56),(184,82),(90,181),(58,188)],gold);b.poly([(58,188),(90,181),(65,155)],ivory);b.poly([(58,188),(70,185),(61,177)],ink);b.line([(152,60),(178,86)],metal,9)
 elif k=='pads':
  b.box((49,50,207,184),15,ink,metal,4)
  for j,y in enumerate((67,106,145)):
   for i,x in enumerate((66,113,160)):b.box((x,y,x+31,y+27),5,[gold,blue,ivory][(i+j)%3])
 elif k=='notes':
  b.line([(103,63),(103,155)],ivory,12);b.line([(103,63),(176,47),(176,138)],ivory,12);b.ell((69,142,108,170),gold);b.ell((142,125,181,153),blue)
 elif k=='microphone':
  b.box((103,48,153,139),22,metal,ivory,3);b.arc((87,72,169,159),0,180,gold,7);b.line([(128,158),(128,181)],ivory,7);b.line([(99,183),(157,183)],ivory,7)
 elif k=='galleryart':
  b.box((48,55,208,177),13,ivory);b.box((60,67,196,165),7,'#5b87ac');b.poly([(60,165),(113,105),(151,142),(176,115),(196,151),(196,165)],'#315f55');b.ell((153,78,176,101),gold)
 else:custom(b,k)
 layer=b.im
 # metallic embossed motif, crisp edges, offset shadow.
 sh=Image.new('RGBA',(W,W));sh.putalpha(layer.getchannel('A').filter(ImageFilter.GaussianBlur(2.5*K)).point(lambda a:int(a*.68)));im.alpha_composite(sh,(0,5*K))
 im.alpha_composite(layer)
 plate=Brush();plate.box((48,199,208,233),10,(8,13,24,164),(255,255,255,92),1)
 plate.text(128,216,badge,15 if len(badge)>6 else 19,ivory);im.alpha_composite(plate.im);im.putalpha(mask4)
 pixels=np.array(im.resize((N,N),Image.Resampling.LANCZOS));pixels[:,:,:3]=np.clip(np.rint(pixels[:,:,:3].astype(np.float32)/4)*4,0,255).astype(np.uint8)
 return Image.fromarray(pixels,'RGBA')
if redraw:
 for i,(label,pkg,category,motif,badge) in enumerate(spec):
  id='ic_r199_'+slug(label);assert any(x['name']==id for x in cat)
  art(label,motif,badge,i).save(D/(id+'.webp'),'WEBP',lossless=True,method=4,exact=True)
 print('Redrawn 129 original Java Finale tiles');sys.exit(0)
mapping=[];report=[]
for i,(label,pkg,category,motif,badge) in enumerate(spec):
 assert pkg not in packages, pkg
 id='ic_r199_'+slug(label)
 assert not any(x['name']==id for x in cat),id
 art(label,motif,badge,i).save(D/(id+'.webp'),'WEBP',lossless=True,method=4,exact=True)
 cat.append(dict(name=id,label=label,stem=label,category=category,source='Original Nexus Studio Java Finale retro illustration',original_size=[N,N],normalized_size=[N,N],packages=pkg))
 packages[pkg]=id
 for act in ref[pkg]:
  comp='ComponentInfo{'+pkg+'/'+act+'}'
  assert comp not in old
  ET.SubElement(r,'item',component=comp,drawable=id);old.add(comp)
 mapping.append(f'{label}|{category}|{pkg}|'+','.join(ref[pkg]))
 report.append(f'{label}\t{pkg}\t{id}\t'+('historical component candidates' if ref[pkg] else 'package suggestion only'))
for path in [BASE/'assets/appfilter.xml',BASE/'res/xml/appfilter.xml']:
 ET.indent(r);ET.ElementTree(r).write(path,encoding='utf-8',xml_declaration=True)
catfile.write_text(json.dumps(cat,ensure_ascii=False,separators=(',',':')));pkfile.write_text(json.dumps(packages,ensure_ascii=False,separators=(',',':')))
drawables=ET.Element('resources')
for category in dict.fromkeys(i['category'] for i in cat):
 ET.SubElement(drawables,'category',title=category)
 for item in cat:
  if item['category']==category:ET.SubElement(drawables,'item',drawable=item['name'])
ET.indent(drawables)
for path in [BASE/'assets/drawable.xml',BASE/'res/xml/drawable.xml']:ET.ElementTree(drawables).write(path,encoding='utf-8',xml_declaration=True)
(ROOT/'tools/release199-mapping.tsv').write_text('app\tpackage\tdrawable\tstatus\n'+'\n'.join(report)+'\n')
# Keep a separate schema-preserving overlay: make_mapping.py merges package-only rows below.
(ROOT/'tools/release199-overlay.tsv').write_text('\n'.join(mapping)+'\n')
print(f'{len(cat)} icons; {len(packages)} package suggestions; {sum(x.tag=="item" for x in r)} component mappings.')
