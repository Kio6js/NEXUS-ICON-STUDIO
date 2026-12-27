from rc6_art import *
from multiprocessing import Pool
spec=json.loads((ROOT/'tools/rc6-apps.json').read_text())
def build(row):
 label,pkg,cat,k,acts=row
 ident='ic_rc6_'+slug(label)
 badge=re.sub(r'[^A-Za-z0-9+ ]','',label.replace('Microsoft ','MS ').replace('Google ','G ').replace('Fossify ','F ').replace('Adobe ','')).upper()
 if len(badge)>10:badge=''.join(x[:3] for x in badge.split())[:10] if ' ' in badge else badge[:10]
 im=art(label,k,badge,0)
 im.save(D/(ident+'.webp'),'WEBP',quality=94,method=5,exact=True)
 return ident
if __name__=='__main__':
 a=BASE/'assets';cat=[x for x in json.loads((a/'catalog.json').read_text()) if not x['name'].startswith('ic_rc6_')]
 pk={k:v for k,v in json.loads((a/'packages.json').read_text()).items() if not v.startswith('ic_rc6_')}
 root=ET.parse(a/'appfilter.xml').getroot()
 for x in list(root):
  if x.get('drawable','').startswith('ic_rc6_'):root.remove(x)
 old={x.get('component') for x in root.findall('item')}
 assert len(cat)==1200 and len(spec)==300
 with Pool(5) as pool: ids=pool.map(build,spec)
 assert len(set(ids))==300
 for (n,p,c,m,acts),i in zip(spec,ids):
  assert p not in pk
  pk[p]=i;cat.append(dict(name=i,label=n,stem=n,category=c,source='Nexus Studio RC6 symbolic artwork',original_size=[256,256],normalized_size=[256,256],packages=p))
  for act in acts:
   key='ComponentInfo{'+p+'/'+act+'}'
   assert key not in old,key
   ET.SubElement(root,'item',component=key,drawable=i);old.add(key)
 (a/'catalog.json').write_text(json.dumps(cat,ensure_ascii=False,separators=(',',':')))
 (a/'packages.json').write_text(json.dumps(pk,separators=(',',':')))
 dr=ET.Element('resources')
 for c in dict.fromkeys(x['category'] for x in cat):
  ET.SubElement(dr,'category',title=c)
  for x in cat:
   if x['category']==c:ET.SubElement(dr,'item',drawable=x['name'])
 for tree,file in [(root,'appfilter.xml'),(dr,'drawable.xml')]:
  ET.indent(tree)
  for dst in (a,BASE/'res/xml'):ET.ElementTree(tree).write(dst/file,encoding='utf-8',xml_declaration=True)
 print(len(cat),len(pk),len(root.findall('item')))
