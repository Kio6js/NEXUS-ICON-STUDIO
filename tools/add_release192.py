"""Add device-report aliases and original retro illustrations. Run once on 1.9.1."""
from retro_brush import *
from retro_motifs import custom
import csv
# name, slug, category, illustration, short title, Persian, Russian
O='OnePlus OPPO Realme'
spec=[
('BakaSU','bakasu','Root tools','reuse','BakaSU','باکاسو','BakaSU'),
('OPPO Calendar','oppo_calendar',O,'calendar','CAL','تقویم اوپو','Календарь OPPO'),
('OPPO Compass','oppo_compass',O,'compass','N','قطب‌نمای اوپو','Компас OPPO'),
('Core Patch N','core_patch_n','Root tools','chip','PATCH','کور پچ N','Core Patch N'),
('Dolby Atmos','dolby_atmos','Media & creative','soundwave','ATMOS','دالبی اتموس','Dolby Atmos'),
('DT2W','dt2w','Root tools','tap','DT2W','دو ضربه برای بیداری','DT2W'),
('Duchamp Essential','duchamp_essential','Xiaomi & Redmi','gear','DC','ابزار دوشان','Duchamp Essential'),
('Game Assistant','oppo_game_assistant',O,'controller','PLAY','دستیار بازی','Игровой помощник'),
('Google TV','google_tv','Global','tv','TV','گوگل تی‌وی','Google TV'),
('Hamrah-E-Aval','hamrah_e_aval','Iranian apps','sim','MCI','همراه اول','Hamrah-E-Aval'),
('iOS Keyboard','ios_keyboard','Professional tools','keyboard','KEYS','صفحه‌کلید iOS','Клавиатура iOS'),
('IR Remote','oppo_ir_remote',O,'remote','IR','کنترل مادون قرمز','ИК-пульт'),
('Junior','blu_junior','Iranian apps','card','JR','بلوجونیور','blu Junior'),
('Google Lens','google_lens','Global','lens','LENS','گوگل لنز','Google Объектив'),
('Mind Pilot','oppo_mind_pilot',O,'pilot','MIND','دستیار هوشمند','Mind Pilot'),
('Mind Space','oppo_mind_space',O,'space','SPACE','فضای ذهن','Mind Space'),
('OPPO Music','oppo_music',O,'reuse','MUSIC','موسیقی اوپو','Музыка OPPO'),
('OCloud','oppo_ocloud',O,'cloud','CLOUD','ابر اوپو','Облако OPPO'),
('OSee','oppo_osee',O,'scanner','SCAN','اسکنر اوپو','OSee'),
('Phone Manager','oppo_phone_manager',O,'shield','CARE','مدیریت گوشی','Диспетчер телефона'),
('Recorder','oppo_recorder',O,'mic','REC','ضبط صدا','Диктофон'),
('Theme Store','oppo_theme_store',O,'brush','THEMES','فروشگاه پوسته','Магазин тем'),
('TOYO VPN','toyo_vpn','VPN & proxy','tunnel','TOYO','تویو وی‌پی‌ان','TOYO VPN'),
('UAC SNI Spoofer','uac_sni_spoofer','VPN & proxy','terminal','SNI','ابزار UAC SNI','UAC SNI Spoofer'),
('WPS Office','wps_office','Professional tools','document','WPS','دبلیو پی اس آفیس','WPS Office'),
('XiaomiParts','xiaomi_parts','Xiaomi & Redmi','chip','PARTS','قطعات شیائومی','XiaomiParts'),
('Leica Moment · 徕卡一瞬','leica_moment','Media & creative','lenscamera','MOMENT','لحظهٔ لایکا','Leica Moment'),
('Hitman Sniper','hitman_sniper','Games','scope','SNIPER','هیتمن اسنایپر','Hitman Sniper'),
('Hitman GO','hitman_go','Games','board','GO','هیتمن گو','Hitman GO'),
('Lara Croft GO','lara_croft_go','Games','relic','GO','لارا کرافت گو','Lara Croft GO'),
]
def motif(b,k):
 if k=='soundwave':
  for j,h in enumerate([36,66,100,132,100,66,36]):
   x=53+j*25;b.box((x-6,120-h/2,x+6,120+h/2),5,ivory if j%2==0 else blue)
 elif k=='tap':
  b.box((77,43,179,187),15,metal,ivory,3);b.box((86,59,170,165),7,'#26384c');b.ell((103,94,153,144),None,blue,6);b.ell((114,105,142,133),gold);b.box((115,174,141,179),2,ink)
 elif k=='keyboard':
  b.box((38,72,218,163),14,metal,ivory,3)
  for y in range(84,127,17):
   for x in range(50,201,23):b.box((x,y,x+17,y+12),3,ink)
  b.box((77,137,178,151),4,ink)
 elif k=='lens':
  for j,(x,y) in enumerate([(57,55),(153,55),(57,151),(153,151)]):
   b.box((x,y,x+46,y+42),12,[blue,gold,'#70a67d','#d56465'][j])
  b.ell((93,87,163,157),ink,ivory,6);b.ell((114,108,142,136),blue)
 elif k=='pilot':
  b.ell((64,57,192,185),ink,metal,5);b.poly([(128,68),(176,150),(128,131),(80,150)],ivory);b.ell((118,110,138,130),gold)
 elif k=='space':
  b.ell((43,67,213,167),None,blue,8);b.ell((71,44,185,158),'#86acd6',ivory,4);b.arc((44,66,212,169),5,175,ivory,8);star(b,188,57,13,gold,4)
 elif k=='cloud':
  b.ell((44,99,128,168),ivory);b.ell((85,59,177,163),ivory);b.ell((143,97,212,168),ivory);b.box((69,123,185,168),17,ivory);b.line([(106,131),(128,106),(150,131)],blue,8);b.line([(128,109),(128,151)],blue,8)
 elif k=='scanner':
  for x,y,dx,dy in [(48,51,1,1),(208,51,-1,1),(48,180,1,-1),(208,180,-1,-1)]:
   b.line([(x+dx*30,y),(x,y),(x,y+dy*30)],ivory,7)
  b.box((86,64,170,166),8,metal);b.line([(96,89),(160,89)],ink,6);b.line([(96,105),(151,105)],ink,6);b.line([(65,121),(191,121)],'#77dc9c',7);b.line([(96,139),(151,139)],ink,6)
 elif k=='mic':
  b.box((105,43,151,140),23,metal,ivory,3)
  for y in range(57,114,11):b.line([(115,y),(141,y)],ink,3)
  b.arc((81,79,175,161),0,180,ivory,8);b.line([(128,160),(128,184)],ivory,8);b.line([(99,184),(157,184)],ivory,8)
 elif k=='document':
  b.box((65,48,171,180),10,metal,ivory,3);b.box((86,59,191,187),9,ivory);b.poly([(156,59),(191,93),(156,93)],blue)
  for y in (108,127,146,165):b.line([(105,y),(171,y)],'#c05847',5)
 elif k=='lenscamera':
  b.box((43,70,213,169),15,metal,ivory,3);b.box((72,53,119,76),7,ivory);b.ell((83,68,173,158),ink,metal,6);b.ell((97,82,159,144),'#335b80',blue,4);b.ell((112,97,144,129),'#18354e',ivory,3);b.ell((176,81,192,97),'#be443b')
 elif k=='scope':
  b.ell((51,43,205,197),'#263645',metal,8);b.ell((65,57,191,183),'#4a7182','#96aeb8',4);b.ell((80,72,176,168),None,ivory,2)
  for a in range(4):
   r=math.pi*a/2;b.line([(128+16*math.cos(r),120+16*math.sin(r)),(128+53*math.cos(r),120+53*math.sin(r))],ivory,3)
  b.ell((124,116,132,124),'#ef7a69')
 elif k=='board':
  b.poly([(44,133),(128,78),(212,133),(128,189)],metal);b.poly([(44,133),(128,189),(212,133),(212,148),(128,202),(44,148)],'#7e8892')
  for j in range(1,4):
   t=j/4;b.line([(44+84*t,133-55*t),(128+84*t,189-56*t)],'#51606f',3);b.line([(44+84*t,133+56*t),(128+84*t,78+55*t)],'#51606f',3)
  b.ell((108,103,148,126),ink,ivory,3);b.poly([(115,111),(141,111),(135,65),(121,65)],ink);b.ell((112,40,144,72),ivory,metal,3);b.ell((108,117,148,137),'#1c2633',metal,3)
 elif k=='relic':
  b.poly([(48,174),(128,42),(207,174)],'#b78a54');b.poly([(66,169),(128,61),(190,169)],'#efd49a');b.poly([(94,169),(128,100),(162,169)],'#40595b')
  for i in range(3):b.line([(72+i*13,174-i*19),(184-i*13,174-i*19)],'#8b683f',4)
  b.poly([(128,92),(147,118),(128,147),(109,118)],'#61c4ab');b.poly([(128,92),(128,147),(109,118)],'#d3f0b5')
 else:custom(b,k)
pal=[('4B86C4','132C59'),('668D8E','294543'),('9B7F62','45322E'),('BA716B','652B38'),('6486AA','293A59'),('6FA187','294F41'),('8176A8','3A2D56'),('CE9853','68432D')]
def art(k,slug,badge):
 top,bot=pal[int(hashlib.sha256(slug.encode()).hexdigest()[:8],16)%len(pal)]
 if k=='scope':top,bot='526E80','141B2D'
 if k=='board':top,bot='89959C','263141'
 if k=='relic':top,bot='B39260','354B3B'
 im=tile(top,bot);b=Brush();motif(b,k);layer=b.im
 sh=Image.new('RGBA',(W,W));sh.putalpha(layer.getchannel('A').filter(ImageFilter.GaussianBlur(3*K)).point(lambda a:int(a*.66)));im.alpha_composite(sh,(0,5*K));im.alpha_composite(layer)
 p=Brush();p.box((65,199,191,232),10,(8,13,24,185),(255,255,255,100),1);p.text(128,215,badge,15 if len(badge)>5 else 18,ivory);im.alpha_composite(p.im);im.putalpha(mask4)
 pixels=np.array(im.resize((N,N),Image.Resampling.LANCZOS));pixels[:,:,:3]=np.clip(np.rint(pixels[:,:,:3].astype(np.float32)/4)*4,0,255).astype(np.uint8)
 return Image.fromarray(pixels,'RGBA')
catfile=BASE/'assets/catalog.json';cat=json.loads(catfile.read_text());assert len(cat)==1037
pkfile=BASE/'assets/packages.json';packages=json.loads(pkfile.read_text());root=ET.parse(BASE/'assets/appfilter.xml').getroot()
old={x.get('component'):x.get('drawable') for x in root if x.tag=='item'}
logs=[x.split('\t') for x in (ROOT/'tools/release192-report.tsv').read_text().splitlines()];assert len(logs)==27
games=[
 ('com.squareenixmontreal.hitmansniperandroid',['com.prime31.UnityPlayerNativeActivity','com.unity3d.player.UnityPlayerActivity','com.unity3d.player.UnityPlayerGameActivity','com.prime31.UnityPlayerNativeActivityFullscreen']),
 ('com.squareenixmontreal.hitmango',['com.squareenixmontreal.hitmango.Prime31UnityPlayerNativeActivityFullscreen','com.prime31.UnityPlayerNativeActivity','com.unity3d.player.UnityPlayerActivity','com.unity3d.player.UnityPlayerGameActivity']),
 ('com.squareenixmontreal.lcgo',['com.unity3d.player.UnityPlayerActivity','com.unity3d.player.UnityPlayerGameActivity','com.prime31.UnityPlayerNativeActivity','com.squareenixmontreal.lcgo.Prime31UnityPlayerNativeActivityFullscreen'])]
refs=[];mapping=[];manifest=[];trans=[]
reuse={'bakasu':'ic_r17_bakasu_resukisu','oppo_music':'ic_global_oneplus_oppo_realme_oppo_music'}
for i,(label,slug,category,k,badge,fa,ru) in enumerate(spec):
 if i<27:
  reported,comp=logs[i];pkg,act=comp.split('/',1);acts=[act];refs.append(f'{pkg}|{act}');status='device report'
 else:pkg,acts=games[i-27];reported=label;status='package verified; activity candidates, device verification pending'
 icon=reuse.get(slug,'ic_r192_'+slug)
 if k!='reuse':
  art(k,slug,badge).save(D/(icon+'.webp'),'WEBP',lossless=True,method=4,exact=True)
  cat.append(dict(name=icon,label=label,stem=label,category=category,source='Original Nexus Studio 1.9.2 retro illustration',original_size=[N,N],normalized_size=[N,N],packages=pkg))
  trans.append(f'icon:{label}|{fa}|{ru}')
 # Generic SIM Toolkit package can have multiple SIMs/carriers. Match only reported activity.
 if pkg!='com.android.stk':assert pkg not in packages;packages[pkg]=icon
 for act in acts:
  c='ComponentInfo{'+pkg+'/'+act+'}';assert c not in old
  ET.SubElement(root,'item',component=c,drawable=icon)
 mapping.append(f'{"BakaSU / ReSukiSU" if slug=="bakasu" else label}|{category}|{pkg}|'+','.join(acts))
 manifest.append(f'{reported}\t{pkg}\t{icon}\t{status}')
 print(i+1,label,icon,flush=True)
for path in [BASE/'assets/appfilter.xml',BASE/'res/xml/appfilter.xml']:
 ET.indent(root);ET.ElementTree(root).write(path,encoding='utf-8',xml_declaration=True)
catfile.write_text(json.dumps(cat,ensure_ascii=False,separators=(',',':')));pkfile.write_text(json.dumps(packages,ensure_ascii=False,separators=(',',':')))
drawables=ET.Element('resources')
for category in dict.fromkeys(i['category'] for i in cat):
 ET.SubElement(drawables,'category',title=category)
 for item in cat:
  if item['category']==category:ET.SubElement(drawables,'item',drawable=item['name'])
ET.indent(drawables)
for path in [BASE/'assets/drawable.xml',BASE/'res/xml/drawable.xml']:ET.ElementTree(drawables).write(path,encoding='utf-8',xml_declaration=True)
with (ROOT/'tools/mapping.tsv').open('a') as f:f.write('\n'.join(mapping)+'\n')
with (ROOT/'tools/component-reference.tsv').open('a') as f:f.write('\n# 1.9.2: user-provided launcher activity report\n'+'\n'.join(refs)+'\n')
(ROOT/'tools/release192-mapping.tsv').write_text('app\tpackage\tdrawable\tstatus\n'+'\n'.join(manifest)+'\n')
t=BASE/'assets/translations.tsv';lines=t.read_text().splitlines();existing={x.split('|',1)[0] for x in lines};t.write_text('\n'.join(lines+[x for x in trans if x.split('|',1)[0] not in existing])+'\n')
print(f'{len(cat)} icons; {len(packages)} package suggestions; {sum(x.tag=="item" for x in root)} components.')
