"""Verify 1.99 release against 1.9.3 source and signed APK."""
import hashlib,sys,json,zipfile,xml.etree.ElementTree as ET
from pathlib import Path
from PIL import Image
root=Path(__file__).resolve().parents[1]
old=Path(sys.argv[1])/'app/src/main'; new=root/'app/src/main'; apk=Path(sys.argv[2])
def load(p,f):return json.loads((p/'assets'/f).read_text())
def comps(p):
 items=list(ET.parse(p/'assets/appfilter.xml').getroot().iter('item'))
 val={x.get('component').removeprefix('ComponentInfo{').removesuffix('}'):x.get('drawable') for x in items}
 assert len(items)==len(val);return val
a,b=load(old,'catalog.json'),load(new,'catalog.json');assert len(a)==1071 and len(b)==1200 and b[:len(a)]==a
pa,pb=load(old,'packages.json'),load(new,'packages.json');assert len(pa)==774 and len(pb)==903 and all(pb[k]==v for k,v in pa.items())
ca,cb=comps(old),comps(new);assert len(ca)==4354 and len(cb)==4389 and all(cb[k]==v for k,v in ca.items())
for f in ('appfilter.xml','drawable.xml'):assert (new/'assets'/f).read_bytes()==(new/'res/xml'/f).read_bytes()
ids={x['name'] for x in b};assert len(ids)==1200 and set(cb.values())<=ids and set(pb.values())<=ids
hashes=set()
for item in a:
 f=item['name']+'.webp';assert (old/'res/drawable-nodpi'/f).read_bytes()==(new/'res/drawable-nodpi'/f).read_bytes(),f
for item in b[len(a):]:
 f=new/'res/drawable-nodpi'/(item['name']+'.webp');im=Image.open(f)
 assert im.size==(256,256) and im.mode=='RGBA' and im.getpixel((0,0))[3]==0
 h=hashlib.sha256(f.read_bytes()).digest();assert h not in hashes;hashes.add(h)
assert (old/'AndroidManifest.xml').read_bytes()==(new/'AndroidManifest.xml').read_bytes()
with zipfile.ZipFile(apk) as z:
 assert z.testzip() is None
 for name in ('catalog.json','packages.json','appfilter.xml','drawable.xml','translations.tsv','ASSET_CREDITS.md'):
  assert z.read('assets/'+name)==(new/'assets'/name).read_bytes(),name
 assert 'classes.dex' in z.namelist()
print('PASS: 1200 icons; 1071 old graphics byte-identical; 129 unique new art tiles; 903 package suggestions; 4389 mapped components; all 4354 previous mappings unchanged; APK content verified.')
