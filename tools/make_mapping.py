import json, re, xml.etree.ElementTree as ET
from pathlib import Path
base=Path(__file__).resolve().parents[1]/'app/src/main'
catalog=json.loads((base/'assets/catalog.json').read_text())
def normalize(name):return re.sub(r'\s+', ' ',name).strip().casefold()
def stem_key(s):
 s=normalize(s)
 return re.sub(r'\s+(?:iphone|ipad|itunes artwork)(?:\s+(?:\d+x|\d+))?$','',s)
def pick(stem,cat):
 target=normalize(stem)
 candidates=[i for i in catalog if i['category']==cat and (normalize(i['stem'])==target or stem_key(i['stem'])==target)]
 if not candidates:
  candidates=[i for i in catalog if i['category']==cat and normalize(i['stem']).startswith(target+' ')]
  if candidates: print('Review prefix fallback',stem,cat)
 if not candidates:raise ValueError((stem,cat))
 def score(i):
  raw=normalize(i['stem']);uncropped='Uncropped icons' in i['source']
  # Phone/tablet artwork is often a transparent PNG vs JPEG with white corners.
  return (stem_key(i['stem'])!=target, not uncropped if cat in ('Phone','Tablet') else raw!=target,
          'iphone' not in raw, 'itunes artwork' in raw, -min(i['original_size']),i['source'])
 return min(candidates,key=score)
root=ET.Element('resources')
# Advisory legacy fallback assets; not every launcher implements them.
for tag,resource in [('iconback','fallback_retro_back'),('iconmask','fallback_retro_mask'),('iconupon','fallback_retro_rim')]:
 if (base/'res/drawable-nodpi'/(resource+'.png')).exists():
  ET.SubElement(root,tag,img=resource,img1=resource)
if (base/'res/drawable-nodpi/fallback_retro_back.png').exists():
 ET.SubElement(root,'scale',factor='0.76')
seen={}; packages={}
def emit(pkg,cls,icon):
 if cls.startswith('.com.'):return
 cls=pkg+cls if cls.startswith('.') else cls
 if not cls or (pkg,cls) in seen:return
 seen[pkg,cls]=icon
 ET.SubElement(root,'item',component=f'ComponentInfo{{{pkg}/{cls}}}',drawable=icon)
for line in (base.parents[2]/'tools/mapping.tsv').read_text().splitlines():
 if not line or line.startswith('#'):continue
 stem,cat,pkg,classes=line.split('|')
 icon=pick(stem,cat)['name']
 for cls in classes.split(','):emit(pkg,cls,icon)
 # The exact reported SIM activity is carrier-specific, not the whole SIM Toolkit package.
 if not (pkg=="com.android.stk" and stem=="Hamrah-E-Aval"):packages.setdefault(pkg,icon)
# The source contains only filtered package/activity identifiers from Lawnicons (Apache-2.0);
# no Lawnicons graphics are included or referenced by this pack.
ref=base.parents[2]/'tools/component-reference.tsv'
if ref.exists():
 for line in ref.read_text().splitlines():
  if not line or line.startswith('#'):continue
  pkg,cls=line.split('|')
  if pkg in packages:emit(pkg,cls,packages[pkg])
overlay=base.parents[2]/'tools/release199-overlay.tsv'
if overlay.exists():
 for line in overlay.read_text().splitlines():
  if not line:continue
  stem,cat,pkg,classes=line.split('|')
  icon=next(i['name'] for i in catalog if i['name'].startswith('ic_r199_') and i['label']==stem)
  packages.setdefault(pkg,icon)
  for cls in classes.split(','):emit(pkg,cls,icon)
ET.indent(root)
for f in [base/'res/xml/appfilter.xml',base/'assets/appfilter.xml']:
 ET.ElementTree(root).write(f,encoding='utf-8',xml_declaration=True)
(base/'assets/packages.json').write_text(json.dumps(packages,indent=2))
print(len(packages),'packages,',len(seen),'component mappings')
