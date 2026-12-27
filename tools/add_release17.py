"""Generate the 175 independent, symbolic retro illustrations in release 1.7.
No logos, game character art, game files, or downloaded APKs are used.
Package/activity metadata is advisory unless verified on a real device.
"""
from retro_motifs import *
import csv, concurrent.futures
from collections import defaultdict
rows=list(csv.DictReader((ROOT/'tools/release17-backlog.tsv').open(encoding='utf-8-sig'),delimiter='\t'))
# Individual semantic motifs and short readable identifiers. Matched to the ordered manifest.
specs={
'Shizuku and companion':"""broom:CANTA|snow:HAIL|ice:ICE BOX|grid:APP MGR NG|shield:INURE|box:PKG MGR|hammer:THOR|check:APP OPS|bag:SHIZU|download:INSTALL X|sliders:INSTALL OPT|blocks:SAI|key:DHIZUKU|person:OWN DROID|palm:ISLAND|snow:FREEZE|terminal:ASHELL YOU|terminal:ASHELL|fox:LOGFOX|book:LIB CHECK|meter:TAKO|folder:MT|folder:MATERIAL|folder:SOLID|folder:X-PLORE|cloud:SWIFT|chip:DSU|sliders:SETEDIT|letter:ZFONT 3|audio:JDSP|display:2ND SCREEN|music:AMBIENT|meter:DROID PERF|graph:SERVICES|bolt:BOOSTER|battery:BATTERY|flame:EXTINGUISH|display:DEXTOP|graph:PENSUM|palette:BLENDR""",
'Root tools':"""root:DFROOT|frog:DIRTYFRAG|ghost:GHOSTLOCK|chip:KSU NEXT|crest:SUKISU|root:BAKASU|blocks:MMRL|box:MREPO|cloud:NEO BACKUP|meter:FRANCO|chip:EX KERNEL|gear:SMARTPACK|bolt:FLASHER|folder:ROOT FILES|check:ROOT CHECK|tool:BUSYBOX|wall:AFWALL+|shield:ADAWAY|layers:LSPOSED|disk:TITANIUM""",
'Professional tools':"""grid:APP MGR|terminal:LADB|bug:BUGJAEGER|display:TERMUX X11|bolt:TERMUX BOOT|grid:TERMUX WIDGET|home:SHELTER|clock:BREVENT|chip:DEV HW|meter:DEVCHECK|chip:AIDA64|battery:ACCUBATT|terminal:TERMIUS|network:KDE|transfer:LOCAL SEND""",
'Emulators, launchers and engines':"""handheld:PPSSPP|wave:DOLPHIN|controller:RETROARCH|duck:DUCKSTATION|disc:NETHERSX2|handheld:VITA3K|dual:MELONDS|controller:LEMUROID|flower:AZAHAR|display:WINLATOR|controller:M64PLUS FZ|ring:SONIC 3 AIR|controller:GAMEHUB|display:GAMENATIVE|compass:SCUMMVM|hex:XASH3D|flame:DEVILUTIONX|mountain:OPENMW|target:DELTA TOUCH|cube:QUAD TOUCH""",
'Native console and PC ports':"""helmet:ALIEN|car:GRID AUTO|speed:GRID LEGENDS|crest:COH|orbit:XCOM 2|city:SAINTS ROW|compass:GUARDIAN|lantern:DEAD CELLS|moon:NIGHTMARES|fist:SOR 4|mask:TMNT|skull:SKUL|star:SEA OF STARS|drop:SLIME|camp:DON'T STARVE|sub:SUBNAUTICA|ice:BELOW ZERO|ring:MANIA PLUS|plant:STARDEW|tree:LIMBO|cards:BALATRO|moon:VAMPIRE|plant:BROTATO|boat:DREDGE|car:WRECKFEST""",
'Mobile games':"""glider:FORTNITE|wave:WUTHERING|bolt:ZENLESS|gem:HONKAI 3RD|globe:POKÉMON GO|helmet:ARENA|bolt:BLOOD STRIKE|target:DELTA FORCE|speed:ASPHALT 8|fist:SHADOW 2|crest:SHADOW 3|plant:PVZ|sun:PVZ 2|bird:ANGRY BIRDS|comet:JETPACK|spool:CUT THE ROPE|candy:CANDY CRUSH|palm:GANGSTAR""",
'Nintendo Switch':"""handheld:EDEN|citrus:CITRON|citrus:YUZU|city:SKYLINE|handheld:SUDACHI|handheld:SUYU|handheld:UZUY EDGE|egg:EGG NS""",
'Nintendo 3DS':"""dual:CITRA MMJ|citrus:MANDARINE""",
'Nintendo DS':"""dual:DRASTIC|snake:NOODS|dual:SUPERNDS|dual:NDS4DROID""",
'Nintendo Wii U':"""display:CEMU""",
'Nintendo GameCube/Wii':"""wave:MMJR2""",
'Nintendo NES/SNES':"""controller:NES.EMU|controller:NOSTALGIA|controller:JOHN NESS|controller:SNES9X|controller:SUPERRETRO""",
'Nintendo Game Boy':"""handheld:MY BOY|handheld:MY OLDBOY|pizza:PIZZA A|pizza:PIZZA C|handheld:JOHN GBAC|handheld:GBA.EMU|handheld:GBC.EMU""",
'Nintendo 64':"""controller:MUPEN64""",
'Nintendo Virtual Boy':"""visor:VIRTUAL BOY""",
'Arcade':"""cabinet:MAME CURRENT|cabinet:MAME 139|cabinet:MAME 37|cabinet:MAMEALL|joystick:NEO.EMU|disc:FLYCAST|joystick:AFBA"""
}
def motif(b,k):
 if k=='broom':
  b.line([(161,43),(106,127)],metal,13);b.poly([(92,109),(137,134),(114,185),(49,160)],gold)
  for i in range(5):b.line([(88+i*9,132+i*4),(66+i*10,167+i*4)],'#a86b40',3)
 elif k in ('snow','ice'):
  if k=='ice':b.poly([(62,83),(128,45),(193,83),(193,157),(128,191),(62,157)],'#9dd7ec')
  for i in range(6):
   a=math.radians(i*60);x,y=128+69*math.cos(a),116+69*math.sin(a);b.line([(128,116),(x,y)],ivory,8)
   for s in (-1,1):
    a2=a+s*.65;b.line([(128+48*math.cos(a),116+48*math.sin(a)),(128+33*math.cos(a2),116+33*math.sin(a2))],ivory,5)
 elif k=='box':
  b.poly([(54,82),(128,47),(202,82),(202,161),(128,192),(54,161)],gold);b.poly([(54,82),(128,113),(202,82),(128,47)],ivory);b.line([(128,114),(128,185)],'#a3703b',7);b.box((112,64,143,89),2,metal)
 elif k=='hammer':
  b.line([(100,167),(160,76)],gold,21);b.box((89,47,190,103),11,metal,ivory,3);b.line([(97,59),(181,59)],ivory,6)
 elif k=='sliders':
  for x,y in [(85,85),(128,143),(171,111)]:
   b.line([(x,49),(x,183)],metal,8);b.box((x-19,y-13,x+19,y+13),9,gold,ivory,3)
 elif k=='key':
  b.ell((52,48,140,136),gold,ivory,5);b.ell((78,73,114,109),ink);b.line([(122,116),(190,178)],gold,16);b.line([(169,157),(183,138)],gold,11)
 elif k=='fox':
  b.poly([(49,51),(103,78),(154,78),(208,51),(194,146),(128,187),(62,146)],'#dc824a');b.poly([(62,119),(128,187),(194,119),(169,149),(87,149)],ivory)
  for x in (94,162):b.ell((x-8,103,x+8,119),ink)
  b.ell((118,145,138,159),ink)
 elif k=='meter':
  b.ell((49,45,207,192),metal,ivory,4);b.ell((60,56,196,181),ink)
  for i in range(9):
   a=math.radians(190+i*20);b.line([(128+49*math.cos(a),119+49*math.sin(a)),(128+59*math.cos(a),119+59*math.sin(a))],ivory,4)
  b.line([(128,119),(169,80)],gold,8);b.ell((119,110,137,128),ivory)
 elif k=='cloud':
  for pos in [(51,100,131,166),(86,62,162,143),(135,94,207,166)]:b.ell(pos,ivory)
  b.box((56,119,201,170),21,ivory);b.line([(128,95),(128,145)],blue,9);b.poly([(105,128),(151,128),(128,153)],blue)
 elif k=='letter':
  b.text(128,115,'Aa',76,ivory);b.line([(69,173),(187,173)],gold,6)
 elif k=='audio':
  for i,h in enumerate([58,94,128,80,111,62]):b.box((55+i*25,119-h/2,69+i*25,119+h/2),5,gold if i%2 else ivory)
 elif k=='display':
  b.box((43,54,213,163),12,metal,ivory,3);b.box((55,66,201,149),6,ink);b.poly([(73,137),(103,107),(129,126),(180,80),(180,137)],blue);b.line([(128,163),(128,183)],metal,9);b.line([(91,183),(165,183)],ivory,7)
 elif k=='battery':
  b.box((52,73,192,161),14,ivory);b.box((191,99,208,135),4,metal);b.box((63,84,180,150),8,'#3f9f70');b.poly([(127,87),(104,119),(124,119),(119,146),(153,111),(133,111)],gold)
 elif k=='palette':
  for x,y,c in [(101,81,'#ea6b63'),(162,100,'#e6c46a'),(129,154,'#6cc6ad'),(73,132,'#82a9e3')]:b.ell((x-37,y-37,x+37,y+37),c,ivory,2)
 elif k=='root':
  b.line([(128,45),(128,105),(128,170)],ivory,12)
  for x,y in [(59,91),(196,91),(63,176),(193,176)]:b.line([(128,118),(x,y)],gold,9);b.ell((x-10,y-10,x+10,y+10),ivory)
  b.ell((112,40,144,72),ivory)
 elif k=='frog':
  b.ell((59,83,197,174),'#67b27e',ivory,3)
  for x in (88,168):b.ell((x-29,52,x+29,109),'#79c38d',ivory,3);b.ell((x-13,67,x+13,94),ink)
  b.arc((93,110,163,151),15,165,ink,6)
 elif k=='tool':
  b.line([(70,175),(168,78)],metal,19);b.arc((137,43,199,105),35,305,ivory,16);b.ell((58,158,82,182),gold)
 elif k=='wall':
  for i,y in enumerate((55,90,125,160)):
   for j in range(3):b.box((47+j*55+(i%2)*3,y,96+j*55+(i%2)*3,y+30),4,'#c45b54',ivory,2)
 elif k=='layers':
  for y,c in [(142,blue),(108,metal),(70,ivory)]:b.poly([(46,y),(128,y-35),(210,y),(128,y+35)],c)
 elif k=='disk':
  b.box((62,49,194,183),16,metal,ivory,3);b.box((73,59,162,95),5,ink);b.box((84,120,172,174),5,ivory);b.line([(96,140),(160,140)],blue,5)
 elif k=='bug':
  b.ell((82,83,174,181),blue,ivory,5);b.ell((103,53,153,100),ivory)
  for i in range(3):
   y=99+i*30;b.line([(80,y),(59,y-10)],metal,7);b.line([(176,y),(197,y-10)],metal,7)
  b.line([(128,88),(128,171)],ivory,5)
 elif k=='handheld':
  b.box((43,70,213,168),25,metal,ivory,3);b.box((86,79,170,158),8,ink);b.box((93,86,163,151),5,'#527d82');b.line([(65,106),(65,135)],ink,7);b.line([(51,120),(79,120)],ink,7);b.ell((181,98,199,116),gold);b.ell((174,126,192,144),blue)
 elif k=='dual':
  b.box((65,38,191,113),12,metal,ivory,3);b.box((78,49,178,101),6,ink);b.box((65,117,191,190),12,ivory);b.box((97,126,159,165),5,ink);b.line([(81,145),(81,169)],blue,6);b.line([(69,157),(93,157)],blue,6);b.ell((166,137,181,152),gold);b.ell((166,160,181,175),'#c47077')
 elif k=='duck':
  b.ell((55,98,170,175),gold);b.ell((104,49,183,128),gold,ivory,2);b.poly([(164,82),(210,101),(164,114)],'#da8051');b.ell((142,69,157,84),ink);b.arc((76,113,139,159),15,165,ivory,5)
 elif k=='disc':
  b.ell((51,42,205,196),metal,ivory,4);b.arc((61,52,195,186),15,145,blue,15);b.arc((61,52,195,186),190,300,gold,12);b.ell((106,97,150,141),ink,ivory,4);b.ell((119,110,137,128),gold)
 elif k=='flower':
  for i in range(6):
   a=i*math.pi/3;x=128+43*math.cos(a);y=116+43*math.sin(a);b.ell((x-29,y-29,x+29,y+29),ivory)
  b.ell((105,93,151,139),gold)
 elif k=='fist':
  b.box((80,91,178,174),23,'#d7b18b',ivory,3)
  for x in (80,106,132,158):b.box((x,55,x+26,109),9,'#e8c29b',ivory,2)
  b.box((65,102,111,151),12,'#d39b73',ivory,3)
 elif k=='skull':
  b.ell((59,45,197,174),ivory);b.box((85,127,171,187),10,ivory)
  for x in [98,158]:b.ell((x-17,87,x+17,121),ink)
  b.poly([(128,120),(117,139),(139,139)],ink)
  for x in (107,128,149):b.line([(x,161),(x,180)],ink,4)
 elif k=='camp':
  b.poly([(48,176),(128,48),(208,176)],gold);b.poly([(128,78),(88,176),(168,176)],ink);b.line([(128,49),(128,176)],ivory,6)
 elif k=='sub':
  b.box((50,92,206,151),27,metal,ivory,3);b.box((104,75,154,96),5,metal);b.line([(127,75),(127,52),(149,52)],ivory,7)
  for x in (85,124,163):b.ell((x-12,106,x+12,130),'#579dbd',ivory,3)
  b.line([(62,114),(43,91)],gold,8);b.line([(62,131),(43,153)],gold,8)
 elif k=='plant':
  b.poly([(85,141),(171,141),(155,186),(101,186)],'#c48655');b.line([(128,141),(128,66)],'#9dc68b',10)
  b.ell((58,63,128,115),'#7fb782');b.ell((128,78,198,130),'#aad39a')
 elif k=='tree':
  b.line([(128,180),(128,75)],metal,15);b.poly([(128,43),(69,128),(187,128)],ivory);b.poly([(128,77),(56,163),(200,163)],'#c0d0da')
 elif k=='cards':
  b.box((54,63,143,180),12,metal,ivory,3);b.box((112,51,200,168),12,ivory,metal,3);b.poly([(156,76),(178,109),(156,142),(134,109)],'#c34d5d');b.text(77,83,'A',20,ink)
 elif k=='boat':
  b.poly([(43,140),(213,140),(184,177),(72,177)],metal);b.line([(128,53),(128,138)],ivory,8);b.poly([(121,58),(70,131),(121,131)],gold);b.poly([(136,78),(178,132),(136,132)],ivory)
 elif k=='glider':
  b.arc((43,37,213,164),180,360,ivory,16);b.line([(50,105),(128,163),(206,105)],metal,5);b.ell((119,157,137,175),gold)
 elif k=='bird':
  b.ell((53,73,181,171),'#db6463',ivory,3);b.poly([(162,108),(209,122),(164,139)],gold);b.ell((136,96,155,115),ink);b.poly([(57,112),(38,70),(89,92)],'#bd565f')
 elif k=='candy':
  b.ell((73,66,183,176),'#dc7198',ivory,5);b.poly([(73,100),(39,80),(39,158),(73,142)],metal);b.poly([(183,100),(217,80),(217,158),(183,142)],gold);b.arc((94,87,162,155),20,340,ivory,9)
 elif k=='citrus':
  b.ell((53,51,203,191),gold,ivory,4);b.ell((65,63,191,179),'#eab15a',ivory,4)
  for i in range(8):
   a=i*math.pi/4;b.line([(128,121),(128+58*math.cos(a),121+58*math.sin(a))],ivory,4)
  b.ell((120,113,136,129),ivory);b.poly([(131,54),(157,38),(185,45),(158,63)],'#6da96e')
 elif k=='egg':
  b.ell((74,44,182,188),ivory,metal,5);b.ell((103,75,153,136),gold)
 elif k=='snake':
  b.line([(73,172),(153,172),(182,142),(153,113),(88,113),(65,87),(93,58),(168,58)],'#8ccb8e',25);b.ell((159,43,189,73),ivory);b.ell((170,49,182,61),ink)
 elif k=='visor':
  b.box((45,63,211,162),36,'#c94e55',ivory,4)
  for x in (61,141):b.box((x,82,x+54,143),17,ink);b.arc((x+4,87,x+50,138),200,320,blue,8)
 elif k=='cabinet':
  b.poly([(70,43),(181,43),(189,80),(174,143),(205,170),(192,190),(60,190),(50,169),(78,140),(62,81)],metal)
  b.box((79,70,177,135),8,ink);b.box((86,77,170,128),5,'#436f78');b.text(128,102,'88',30,ivory)
  b.line([(91,145),(91,169)],ink,5);b.ell((82,137,100,155),'#d36465');b.ell((152,151,169,168),gold)
 elif k=='joystick':
  b.poly([(57,141),(199,141),(215,174),(196,188),(58,188),(41,174)],metal);b.line([(107,153),(99,80)],ivory,12);b.ell((71,43,128,100),'#d56365',ivory,4);b.ell((156,143,183,170),gold)
 else:custom(b,k)
# Draw varied jewel-tone, embossed themes.
colors=[('3f70a0','142b4e'),('d06455','4d2029'),('7da272','254d49'),('8a7db6','3e2d58'),('bd9656','604029'),('397f86','1e3d50'),('647b91','293748'),('bd7c9c','562c45'),('5ca5b8','224b59'),('a1a39c','3c444e'),('6a8eab','30475e'),('a17355','522c32'),('495566','121e2e'),('78984c','334b29'),('a16a96','542b5a')]
def image(label,m,badge,category):
 idx=int(hashlib.sha256(label.encode()).hexdigest()[:8],16)
 top,bottom=colors[idx%len(colors)]
 if category=='Root tools':top,bottom=[('725e81','21243b'),('586e86','192a41'),('637f68','233c33'),('98745d','462b34')][idx%4]
 im=tile(top,bottom);b=Brush();motif(b,m);layer=b.im
 sh=Image.new('RGBA',(W,W));sh.putalpha(layer.getchannel('A').filter(ImageFilter.GaussianBlur(3*K)).point(lambda a:int(a*.66)));im.alpha_composite(sh,(0,5*K))
 im.alpha_composite(layer)
 plate=Brush();size=18 if len(badge)<=6 else 15 if len(badge)<=12 else 13
 font=ImageFont.truetype('DejaVuSans-Bold.ttf',size*K)
 while font.getlength(badge)>213*K:
  size-=1;font=ImageFont.truetype('DejaVuSans-Bold.ttf',size*K)
 width=min(224,max(92,font.getlength(badge)/K+20))
 plate.box((128-width/2,200,128+width/2,232),10,(8,13,24,185),(255,255,255,100),1);plate.text(128,216,badge,size,ivory)
 im.alpha_composite(plate.im);im.putalpha(mask4)
 pixels=np.array(im.resize((N,N),Image.Resampling.LANCZOS))
 pixels[:,:,:3]=np.clip(np.rint(pixels[:,:,:3].astype(np.float32)/4)*4,0,255).astype(np.uint8)
 return Image.fromarray(pixels,'RGBA')
catfile=BASE/'assets/catalog.json'
catalog=json.loads(catfile.read_text())
assert len(catalog)==862
ids={x['name'] for x in catalog}; current_packages=json.loads((BASE/'assets/packages.json').read_text())
grouped=defaultdict(list)
for r in rows:grouped[r['category']].append(r)
work=[]; mappings=[]; refs=[]; pending=[]
for category,group in grouped.items():
 sam=specs[category].split('|')
 assert len(sam)==len(group),(category,len(sam),len(group))
 for row,spec in zip(group,sam):
  label=row['app'];m,badge=spec.split(':',1)
  cat={'Shizuku and companion':'Shizuku & companion','Native console and PC ports':'Game ports','Mobile games':'Games','Emulators, launchers and engines':'Emulators'}.get(category,'Nintendo emulators' if category.startswith('Nintendo') else 'Arcade emulators' if category=='Arcade' else category)
  id='ic_r17_'+slug(label)
  assert id not in ids,id;ids.add(id)
  pkgs=[p for p in row['package_candidates'].split('; ') if p]
  work.append((id,label,m,badge,category))
  catalog.append(dict(name=id,label=label,stem=label,category=cat,source='Original Nexus Studio 1.7 retro illustration',original_size=[N,N],normalized_size=[N,N],packages=','.join(pkgs)))
  allacts=[a for a in row['activity_candidates'].split('; ') if a]
  if not pkgs:pending.append(f'{label}|manual artwork only')
  for pkg in pkgs:
   assert pkg not in current_packages,(label,pkg);current_packages[pkg]=id
   acts=sorted({a.split('/',1)[1] for a in allacts if a.startswith(pkg+'/')})
   if not acts:
    # Compact list of *provisional* conventional entrypoints; never claim an installed test.
    acts=['.MainActivity','.ui.MainActivity','.activity.MainActivity','.LauncherActivity','.SplashActivity']
    if cat=='Game ports' or cat=='Games':acts+=['com.unity3d.player.UnityPlayerActivity','com.unity3d.player.UnityPlayerGameActivity','com.epicgames.ue4.GameActivity','com.epicgames.unreal.GameActivity','org.libsdl.app.SDLActivity']
    pending.append(f'{label}|{pkg}|provisional component patterns')
   else:refs.extend(f'{pkg}|{a}' for a in acts)
   mappings.append(f'{label}|{cat}|{pkg}|'+','.join(acts))
def render_job(job):
 id,label,m,badge,category=job
 image(label,m,badge,category).save(D/(id+'.webp'),'WEBP',lossless=True,method=4,exact=True)
with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
 for i,_ in enumerate(pool.map(render_job,work),1):
  if i%25==0:print(f'Generated {i}/{len(work)}',flush=True)
assert len(work)==175 and len(catalog)==1037
with (ROOT/'tools/mapping.tsv').open('a') as f:f.write('\n'.join(mappings)+'\n')
refpath=ROOT/'tools/component-reference.tsv';refpath.write_text('\n'.join(dict.fromkeys(refpath.read_text().splitlines()+refs))+'\n')
catfile.write_text(json.dumps(catalog,ensure_ascii=False,separators=(',',':')))
root=ET.Element('resources')
for cat in dict.fromkeys(i['category'] for i in catalog):
 ET.SubElement(root,'category',title=cat)
 for i in catalog:
  if i['category']==cat:ET.SubElement(root,'item',drawable=i['name'])
ET.indent(root)
for p in [BASE/'assets/drawable.xml',BASE/'res/xml/drawable.xml']:ET.ElementTree(root).write(p,encoding='utf-8',xml_declaration=True)
(ROOT/'tools/release17-pending.tsv').write_text('\n'.join(pending)+'\n')
print(f'{len(work)} new illustrations, {len(catalog)} total, {len(mappings)} package candidates and {len(refs)} reference components.')
