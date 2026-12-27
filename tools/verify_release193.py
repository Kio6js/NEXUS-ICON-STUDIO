"""Verify 1.9.3 against the 1.9.2 source and signed APK."""
import hashlib,sys,json,zipfile,xml.etree.ElementTree as ET
from pathlib import Path
from PIL import Image
root=Path(__file__).resolve().parents[1]
old=Path(sys.argv[1])/'app/src/main'; new=root/'app/src/main'; apk=Path(sys.argv[2])
def load(p,f):return json.loads((p/'assets'/f).read_text())
def comps(p):
    items=list(ET.parse(p/'assets/appfilter.xml').getroot().iter('item'))
    val={x.get('component').removeprefix('ComponentInfo{').removesuffix('}'):x.get('drawable') for x in items}
    assert len(items)==len(val)
    return val
a,b=load(old,'catalog.json'),load(new,'catalog.json');assert len(a)==1065 and len(b)==1071 and b[:len(a)]==a
pa,pb=load(old,'packages.json'),load(new,'packages.json');assert len(pa)==772 and len(pb)==774 and all(pb[k]==v for k,v in pa.items())
ca,cb=comps(old),comps(new);assert len(ca)==4323 and len(cb)==4354 and all(cb[k]==v for k,v in ca.items())
for f in ('appfilter.xml','drawable.xml'):assert (new/'assets'/f).read_bytes()==(new/'res/xml'/f).read_bytes()
ids={x['name'] for x in b};assert len(ids)==1071 and set(cb.values())<=ids and set(pb.values())<=ids
assert pb['com.coloros.contacts']=='ic_phone_phone_uncropped'
coloros=[v for k,v in cb.items() if k.startswith('com.coloros.contacts/')]
assert coloros.count('ic_phone_phone_uncropped')==18 and coloros.count('ic_phone_contacts_uncropped')==6
hashes=set()
for item in a:
    f=item['name']+'.webp';assert (old/'res/drawable-nodpi'/f).read_bytes()==(new/'res/drawable-nodpi'/f).read_bytes(),f
for item in b[len(a):]:
    f=new/'res/drawable-nodpi'/(item['name']+'.webp');im=Image.open(f)
    assert im.size==(256,256) and im.mode=='RGBA' and im.getpixel((0,0))[3]==0
    h=hashlib.sha256(f.read_bytes()).digest();assert h not in hashes;hashes.add(h)
ns='{http://schemas.android.com/apk/res/android}'
manifest=ET.parse(new/'AndroidManifest.xml').getroot()
app=manifest.find('application');aliases=app.findall('activity-alias')
assert len(aliases)==6 and sum(x.get(ns+'enabled')=='true' for x in aliases)==1
for alias in aliases:
    assert alias.get(ns+'targetActivity')=='.MainActivity'
    assert 'io.nexus.retroicons/io.nexus.retroicons'+alias.get(ns+'name') in cb
assert not any(c.get(ns+'name')=='android.intent.category.LAUNCHER' for c in app.find('activity').iter('category'))
assert app.find('service').get(ns+'permission')=='android.permission.BIND_QUICK_SETTINGS_TILE'
assert not manifest.findall('uses-permission')
with zipfile.ZipFile(apk) as z:
    assert z.testzip() is None
    for name in ('catalog.json','packages.json','appfilter.xml','drawable.xml','translations.tsv','ASSET_CREDITS.md'):
        assert z.read('assets/'+name)==(new/'assets'/name).read_bytes(),name
    assert 'classes.dex' in z.namelist()
print('PASS: 1071 icons; all 1065 old illustrations and 4323 component entries unchanged; 6 unique Nexus identities; 774 packages; 4354 components; 24 provisional ColorOS contacts/dialer candidates; 6 launcher aliases and recovery service declared; APK assets verified.')
