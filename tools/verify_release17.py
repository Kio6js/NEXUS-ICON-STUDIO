import sys,json,xml.etree.ElementTree as ET,zipfile,hashlib
from pathlib import Path
from PIL import Image
old,new,apk=map(Path,sys.argv[1:4])
def main(root):return root/'app/src/main'
o,n=main(old),main(new)
oc=json.loads((o/'assets/catalog.json').read_text());nc=json.loads((n/'assets/catalog.json').read_text())
assert len(oc)==862 and len(nc)==1037
assert nc[:len(oc)]==oc
ids={x['name'] for x in nc};assert len(ids)==len(nc)
for f in (o/'res/drawable-nodpi').iterdir():assert (n/'res/drawable-nodpi'/f.name).read_bytes()==f.read_bytes(),f.name
digest=set()
for x in nc:
 f=n/'res/drawable-nodpi'/(x['name']+'.webp')
 with Image.open(f) as im:assert im.size==(256,256) and im.mode=='RGBA',f.name
 if x['name'].startswith('ic_r17_'):
  h=hashlib.sha256(f.read_bytes()).digest();assert h not in digest;digest.add(h)
assert len(digest)==175
def components(p):return {x.get('component'):x.get('drawable') for x in ET.parse(p/'assets/appfilter.xml').getroot().iter('item')}
ocm,ncm=components(o),components(n);assert all(ncm.get(k)==v for k,v in ocm.items())
op=json.loads((o/'assets/packages.json').read_text());np=json.loads((n/'assets/packages.json').read_text());assert all(np.get(k)==v for k,v in op.items())
assert len(np)==743 and len(ncm)==4284
assert set(np.values())|set(ncm.values()) <= ids
assert (n/'assets/appfilter.xml').read_bytes()==(n/'res/xml/appfilter.xml').read_bytes()
assert (n/'assets/drawable.xml').read_bytes()==(n/'res/xml/drawable.xml').read_bytes()
drawids=[x.get('drawable') for x in ET.parse(n/'assets/drawable.xml').getroot().iter('item')]
assert len(drawids)==len(ids) and set(drawids)==ids
with zipfile.ZipFile(apk) as z:
 assert z.testzip() is None
 assert all(z.read('assets/'+a)==(n/'assets'/a).read_bytes() for a in ('catalog.json','packages.json','appfilter.xml','drawable.xml','ASSET_CREDITS.md'))
 for x in nc:
  suffix='/'+x['name']+'.webp';candidates=[f for f in z.namelist() if f.endswith(suffix)]
  assert len(candidates)==1,x['name'];assert z.read(candidates[0])==(n/'res/drawable-nodpi'/(x['name']+'.webp')).read_bytes()
 dex=z.read('classes.dex')
 for line in (b'Nexus Studio',b'Made by Kiyarash',b'All rights reserved.',b'Made by Kiyarash Farhid',b'Telegram ID: @linuxzte',b'StudioSplash',b'Motion;'):
  assert line in dex,line
 assert b'get primision' not in dex and b'Backuping' not in dex
print('PASS: 1,037 artwork files; 175 unique new artwork hashes; 743 package suggestions; 4,284 component entries; all old images and mapping targets exactly preserved; compiled splash and corrected text present.')
