#!/usr/bin/env python3
"""Bake a consistent rounded-square silhouette into transparent PNGs.

Run AFTER import_icons.py; repeat by importing from original first.
Uses only supplied artwork except the independently drawn companion icons.
"""
from pathlib import Path
import json,re,math
from PIL import Image,ImageDraw,ImageChops,ImageFilter,ImageOps
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]
BASE=ROOT/'app/src/main'; D=BASE/'res/drawable-nodpi'
S=256; pad=5; inner=S-pad*2; AA=4
catalog=json.loads((BASE/'assets/catalog.json').read_text())
catalog=[i for i in catalog if i.get('category')!='Retro additions']
# Explicit crop style: iOS 6-era rounded-square with a generous 22% corner radius.
mask4=Image.new('L',(S*AA,S*AA),0)
ImageDraw.Draw(mask4).rounded_rectangle((pad*AA,pad*AA,(S-pad)*AA-1,(S-pad)*AA-1),radius=round(inner*.23*AA),fill=255)
mask=mask4.resize((S,S),Image.Resampling.LANCZOS)
def normalized(im):
 im=im.convert('RGBA')
 # Trim only a transparent outer margin, not artwork. The >48 threshold excludes drop-shadow fringe.
 alpha=im.getchannel('A')
 box=alpha.point(lambda a:255 if a>=48 else 0).getbbox()
 if box:
  w,h=box[2]-box[0],box[3]-box[1]
  if w>=im.width*.65 and h>=im.height*.65 and min(w,h)/max(w,h)>.85:
   im=im.crop(box)
 # Use fill so no extra canvas/white corner; extremely non-square files can lose an edge.
 im=ImageOps.fit(im,(inner,inner),method=Image.Resampling.LANCZOS)
 canvas=Image.new('RGBA',(S,S))
 canvas.alpha_composite(im,(pad,pad))
 canvas.putalpha(ImageChops.multiply(canvas.getchannel('A'),mask))
 return canvas
# All original resource names survive for launcher-specific manual selections.
# Cropped JPEG variants with white corners use their original alpha-bearing counterpart.
clean={ (i['category'],i['stem'].casefold()): i for i in catalog if 'Uncropped icons' in i['source'] }
raw={i['name']:Image.open(D/(i['name']+'.png')).convert('RGBA') for i in catalog}
substituted=0
for i in catalog:
 source=raw[i['name']]
 if 'Cropped icons/' in i['source'] and 'Uncropped icons/' not in i['source']:
  alternate=clean.get((i['category'],i['stem'].casefold()))
  if alternate:
   source=raw[alternate['name']];i['normalized_from']=alternate['source'];substituted+=1
 i['normalized_size']=[S,S]
 normalized(source).save(D/(i['name']+'.png'),optimize=True)
# Original companion illustrations, no external mark or artwork copied.
def gradient(top,bottom):
 im=Image.new('RGBA',(S,S)); dr=ImageDraw.Draw(im)
 for y in range(S):
  p=y/(S-1); rgb=tuple(round(top[j]*(1-p)+bottom[j]*p) for j in range(3))
  dr.line((0,y,S,y),fill=rgb+(255,))
 # soft radial glow, glossy translucent top, faint edge shading
 light=Image.new('RGBA',(S,S)); l=ImageDraw.Draw(light);l.ellipse((-75,-180,330,131),fill=(255,255,255,40));light=light.filter(ImageFilter.GaussianBlur(8))
 im=Image.alpha_composite(im,light)
 return im
def glyph(kind, color):
 g=Image.new('RGBA',(S,S));d=ImageDraw.Draw(g)
 if kind=='plane':
  d.polygon([(52,122),(208,60),(172,205),(120,155),(88,185),(94,141)],fill=color)
  d.polygon([(94,141),(185,80),(120,155)],fill=(133,185,213,255))
  d.polygon([(94,141),(88,185),(120,155)],fill=(166,204,223,255))
 elif kind=='headset':
  d.arc((50,44,206,205),180,360,fill=color,width=19)
  d.rounded_rectangle((43,119,81,199),radius=14,fill=color)
  d.rounded_rectangle((175,119,213,199),radius=14,fill=color)
  d.arc((74,72,182,219),0,75,fill=color,width=7)
  d.rounded_rectangle((113,205,145,217),radius=6,fill=color)
 elif kind=='spark':
  d.polygon([(128,36),(151,102),(217,126),(151,151),(128,219),(103,151),(36,126),(103,102)],fill=color)
  d.polygon([(199,35),(207,55),(228,63),(207,71),(199,92),(191,71),(170,63),(191,55)],fill=(231,246,255,235))
 elif kind=='chat':
  d.rounded_rectangle((46,57,211,179),radius=35,fill=color)
  d.polygon([(77,164),(64,209),(122,168)],fill=color)
  for x in (91,128,165):d.ellipse((x-8,110,x+8,126),fill=(35,104,102,255))
 elif kind=='space':
  d.rounded_rectangle((54,48,202,208),radius=22,outline=color,width=13)
  for y,l in [(87,75),(119,86),(151,56)]:d.rounded_rectangle((82,y,82+l,y+8),radius=4,fill=color)
 return g
def companion(id,label,top,bottom,kind):
 im=gradient(top,bottom);g=glyph(kind,(247,251,255,255))
 shadow=Image.new('RGBA',(S,S));shadow.putalpha(g.getchannel('A').filter(ImageFilter.GaussianBlur(4)).point(lambda a:int(a*.45)))
 shifted=Image.new('RGBA',(S,S));shifted.alpha_composite(shadow,(0,4))
 im=Image.alpha_composite(im,shifted);im=Image.alpha_composite(im,g)
 im=normalized(im);im.save(D/(id+'.png'),optimize=True)
 catalog.append(dict(name=id,label=label,stem=label,category='Retro additions',source='Original Nexus companion artwork',original_size=[S,S],normalized_size=[S,S]))
companion('ic_retro_telegram','Telegram',(35,172,235),(3,82,155),'plane')
companion('ic_retro_telegram_red','Telegram (red)',(244,110,103),(156,22,42),'plane')
companion('ic_retro_headphones','Headphones',(95,107,124),(25,30,41),'headset')
companion('ic_retro_spark','Gemini / Assistant',(104,145,238),(43,44,147),'spark')
companion('ic_retro_chat','AI chat',(75,178,166),(25,91,89),'chat')
companion('ic_retro_space','Essential Space',(127,139,159),(33,45,63),'space')
(BASE/'assets/catalog.json').write_text(json.dumps(catalog,ensure_ascii=False,indent=2))
root=ET.Element('resources')
for cat in ['Phone','Third-party','Tablet','Archive extras','Retro additions']:
 ET.SubElement(root,'category',title=cat)
 for i in catalog:
  if i['category']==cat: ET.SubElement(root,'item',drawable=i['name'])
ET.indent(root)
for path in [BASE/'res/xml/drawable.xml',BASE/'assets/drawable.xml']:
 ET.ElementTree(root).write(path,encoding='utf-8',xml_declaration=True)
print(len(catalog),'icons;',substituted,'white-background variants sourced from original transparent versions')
