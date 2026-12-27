"""Integrity check against prior release and compiled APK."""
import sys,json,xml.etree.ElementTree as ET,zipfile
from pathlib import Path
from PIL import Image
old,new,apk=map(Path,sys.argv[1:4])
def main(root):return root/'app/src/main'
o,n=main(old),main(new)
oc=json.loads((o/'assets/catalog.json').read_text()); nc=json.loads((n/'assets/catalog.json').read_text())
assert len(oc)==715 and len(nc)==862
assert all(x in nc for x in oc)
ids={x['name'] for x in nc};assert len(ids)==len(nc)
for f in (o/'res/drawable-nodpi').iterdir():assert (n/'res/drawable-nodpi'/f.name).read_bytes()==f.read_bytes(),f.name
for x in nc:
 f=n/'res/drawable-nodpi'/(x['name']+'.webp')
 with Image.open(f) as im:assert im.size==(256,256) and im.mode=='RGBA',f.name
def components(p):return {x.get('component'):x.get('drawable') for x in ET.parse(p/'assets/appfilter.xml').getroot().iter('item')}
ocm,ncm=components(o),components(n);assert not(set(ocm)-set(ncm))
op=json.loads((o/'assets/packages.json').read_text());np=json.loads((n/'assets/packages.json').read_text());assert not(set(op)-set(np))
assert len(np)==537 and len(ncm)==3679
assert set(np.values())|set(ncm.values()) <= ids
for p in ('assets/appfilter.xml','res/xml/appfilter.xml','assets/drawable.xml','res/xml/drawable.xml'):
 assert (n/p).exists()
assert (n/'assets/appfilter.xml').read_bytes()==(n/'res/xml/appfilter.xml').read_bytes()
assert (n/'assets/drawable.xml').read_bytes()==(n/'res/xml/drawable.xml').read_bytes()
with zipfile.ZipFile(apk) as z:
 assert z.testzip() is None
 assert all(z.read('assets/'+a)==(n/'assets'/a).read_bytes() for a in ('catalog.json','packages.json','appfilter.xml','drawable.xml'))
 for x in nc:
  suffix='/'+x['name']+'.webp'
  candidates=[f for f in z.namelist() if f.endswith(suffix)]
  assert len(candidates)==1,x['name']
  assert z.read(candidates[0])==(n/'res/drawable-nodpi'/(x['name']+'.webp')).read_bytes()
 dex=z.read('classes.dex')
 for line in (b'Made by kiyarash farhid',b'Do not copy without get primision from developer',b'Telegram id:@linuxzte'):
  assert line in dex,line
print('PASS: 862 catalog images, 537 packages, 3679 component entries, old components and images retained, APK asset and developer text verification.')
