"""Generate original Nexus identity tiles and add ColorOS contacts candidate aliases."""
import json,xml.etree.ElementTree as ET
from pathlib import Path
from PIL import Image,ImageDraw,ImageFilter
p=Path(__file__).resolve().parents[1]/'app/src/main';assets=p/'assets';d=p/'res/drawable-nodpi'
catalog=json.loads((assets/'catalog.json').read_text());pk=json.loads((assets/'packages.json').read_text());root=ET.parse(assets/'appfilter.xml').getroot()
ids={x['name'] for x in catalog};seen={x.get('component') for x in root if x.tag=='item'}
def add(pkg,activity,icon):
 c='ComponentInfo{'+pkg+'/'+activity+'}'
 if c not in seen:ET.SubElement(root,'item',component=c,drawable=icon);seen.add(c)
# Package provided by device owner; exact activity still unknown. Distinguish phone and contacts classes.
pkg='com.coloros.contacts';pk[pkg]='ic_phone_phone_uncropped'
phones=['com.android.contacts.activities.DialtactsActivity','com.android.contacts.activities.DialtactsActivityAlias','com.android.contacts.activities.TwelveKeyDialer','com.android.contacts.DialtactsActivity','com.android.contacts.DialerActivity','com.android.contacts.DialtactsActivityAlias','com.android.contacts.DialtactsDialerEntryActivity','com.android.contacts.DialtactsPhoneEntryActivity','com.oppo.contacts.OppoDialtactsActivity','com.coloros.contacts.DialtactsActivity','com.coloros.contacts.DialerActivity','com.coloros.contacts.MainActivity','com.coloros.contacts.activities.DialtactsActivity','com.coloros.contacts.activities.DialerActivity','com.oplus.contacts.DialtactsActivity','com.oplus.contacts.activities.DialtactsActivity','com.android.contacts.activities.DialtactsDialerEntryActivity','com.android.contacts.activities.DialtactsPhoneEntryActivity']
contacts=['com.android.contacts.activities.PeopleActivity','com.android.contacts.activities.ContactsActivity','com.coloros.contacts.activities.ContactsActivity','com.coloros.contacts.activities.PeopleActivity','com.coloros.contacts.ContactsActivity','com.oplus.contacts.activities.ContactsActivity']
for a in phones:add(pkg,a,'ic_phone_phone_uncropped')
for a in contacts:add(pkg,a,'ic_phone_contacts_uncropped')
# Keep both classes in mapping source for regeneration; phone package suggestion first.
mfile=p.parents[2]/'tools/mapping.tsv'
with mfile.open('a') as f:f.write('Phone|Phone|'+pkg+'|'+','.join(phones)+'\nContacts|Phone|'+pkg+'|'+','.join(contacts)+'\n')
themes={'original':('#273248','#54647a',['#83a3e6','#f6c875','#73cbb6','#c3a9e3']),'material':('#e9eef8','#b9c9e6',['#4b76bf','#dca750','#469b84','#9b7ac4']),'steel':('#282e35','#697580',['#a0b7e9','#ffcd81','#87ceb9','#c9a9e2']),'silk':('#eef1f6','#b5c3d9',['#779beb','#f7bd78','#72bbad','#a99cdb']),'aqua':('#163b42','#428c90',['#d5fff3','#7be5cc','#6bb8d1','#b6ddce']),'void':('#0c0c0d','#27292b',['#f0f0f0','#f0f0f0','#e63d48','#f0f0f0'])}
package='io.nexus.retroicons'
for key,(lo,hi,colors) in themes.items():
 name='ic_r193_nexus_'+key
 # Original Nexus four-tile motif, independent identity artwork, same transparent rounded silhouette.
 S=512;im=Image.new('RGBA',(S,S));mask=Image.new('L',(S,S));md=ImageDraw.Draw(mask);md.rounded_rectangle((10,10,502,502),110,fill=255)
 from PIL import ImageColor
 a,b=ImageColor.getrgb(hi),ImageColor.getrgb(lo);draw=ImageDraw.Draw(im)
 for y in range(S):
  t=y/(S-1);draw.line((0,y,S,y),fill=tuple(round(x*(1-t)+z*t) for x,z in zip(a,b))+(255,))
 im.putalpha(mask);draw=ImageDraw.Draw(im)
 draw.rounded_rectangle((13,13,499,499),107,outline=(255,255,255,100),width=4)
 for i,c in enumerate(colors):
  x=100+(i%2)*166;y=100+(i//2)*166
  if key=='void':
   for rr in range(5):
    for cc in range(5):
     xx=x+cc*28;yy=y+rr*28;draw.ellipse((xx,yy,xx+18,yy+18),fill=c)
  else:
   draw.rounded_rectangle((x+4,y+12,x+143,y+151),37,fill=(9,14,24,85))
   draw.rounded_rectangle((x,y,x+143,y+143),36,fill=c)
   if key in ['original','steel','aqua']:draw.rounded_rectangle((x+6,y+5,x+137,y+60),29,fill=tuple(min(255,v+34) for v in ImageColor.getrgb(c)))
 if key=='void':draw.ellipse((387,384,401,398),fill='#e63d48')
 im=im.resize((256,256),Image.Resampling.LANCZOS)
 im.save(d/(name+'.webp'),'WEBP',lossless=True,method=4)
 catalog.append(dict(name=name,label='Nexus Retro · '+key.title(),stem='Nexus Retro · '+key.title(),category='Retro additions',source='Original Nexus Studio 1.9.3 identity',original_size=[256,256],normalized_size=[256,256],packages=package))
 alias='Launcher'+key.title();add(package,package+'.'+alias,name)
 with mfile.open('a') as f:f.write('Nexus Retro · '+key.title()+'|Retro additions|'+package+'|'+package+'.'+alias+ (',' + package+'.MainActivity' if key=='original' else '')+'\n')
 # Adaptive launcher compound resources: no new libraries required.
 mip=p/'res/mipmap-anydpi-v26';mip.mkdir(exist_ok=True)
 (mip/('nexus_'+key+'.xml')).write_text('<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android"><background android:drawable="@android:color/black"/><foreground android:drawable="@drawable/'+name+'"/></adaptive-icon>')
 # Legacy icon resources are always available pre-26.
add(package,package+'.MainActivity','ic_r193_nexus_original');pk[package]='ic_r193_nexus_original'
(assets/'catalog.json').write_text(json.dumps(catalog,ensure_ascii=False,separators=(',',':')));(assets/'packages.json').write_text(json.dumps(pk,ensure_ascii=False,separators=(',',':')))
ET.indent(root)
for f in [assets/'appfilter.xml',p/'res/xml/appfilter.xml']:ET.ElementTree(root).write(f,encoding='utf-8',xml_declaration=True)
drawables=ET.Element('resources')
for cat in dict.fromkeys(i['category'] for i in catalog):
 ET.SubElement(drawables,'category',title=cat)
 for item in catalog:
  if item['category']==cat:ET.SubElement(drawables,'item',drawable=item['name'])
ET.indent(drawables)
for f in [assets/'drawable.xml',p/'res/xml/drawable.xml']:ET.ElementTree(drawables).write(f,encoding='utf-8',xml_declaration=True)
print(len(catalog),len(pk),len(seen))
