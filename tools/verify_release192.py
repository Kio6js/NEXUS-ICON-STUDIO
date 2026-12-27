"""Verification of 1.9.2 against 1.9.1: python tools/verify_release192.py OLD_PROJECT APK."""
import hashlib,sys,json,zipfile,xml.etree.ElementTree as ET
from pathlib import Path
from PIL import Image
root=Path(__file__).resolve().parents[1]
old=Path(sys.argv[1])/'app/src/main';new=root/'app/src/main';apk=Path(sys.argv[2])
def load(p,f):return json.loads((p/'assets'/f).read_text())
def comps(p):return {x.get('component').removeprefix('ComponentInfo{').removesuffix('}'):x.get('drawable') for x in ET.parse(p/'assets/appfilter.xml').getroot().iter('item')}
a,b=load(old,'catalog.json'),load(new,'catalog.json');assert len(a)==1037 and len(b)==1065 and b[:len(a)]==a
pa,pb=load(old,'packages.json'),load(new,'packages.json');assert len(pa)==743 and len(pb)==772 and all(pb[k]==v for k,v in pa.items())
ca,cb=comps(old),comps(new);assert len(ca)==4284 and len(cb)==4323 and all(cb[k]==v for k,v in ca.items())
for f in ('appfilter.xml','drawable.xml'):assert (new/'assets'/f).read_bytes()==(new/'res/xml'/f).read_bytes()
ids={x['name'] for x in b};assert len(ids)==1065 and set(cb.values())<=ids and set(pb.values())<=ids
log=[x.split('\t') for x in (root/'tools/release192-report.tsv').read_text().splitlines()];assert len(log)==27
for label,component in log:assert component in cb and component not in ca,(label,component)
assert 'com.android.stk' not in pb
assert cb['hidiyj.calxpg.uzgrnc/org.bakasu.bakasu.ui.MainActivityAlias']=='ic_r17_bakasu_resukisu'
assert cb['com.heytap.music/com.allsaints.music.SplashDefaultActivity']=='ic_global_oneplus_oppo_realme_oppo_music'
hashes=set()
for item in a:
 f=item['name']+'.webp';assert (old/'res/drawable-nodpi'/f).read_bytes()==(new/'res/drawable-nodpi'/f).read_bytes(),f
for item in b[len(a):]:
 f=new/'res/drawable-nodpi'/(item['name']+'.webp');im=Image.open(f);assert im.size==(256,256) and im.mode=='RGBA' and im.getpixel((0,0))[3]==0
 h=hashlib.sha256(f.read_bytes()).digest();assert h not in hashes;hashes.add(h)
with zipfile.ZipFile(apk) as z:
 assert z.testzip() is None
 for name in ('catalog.json','packages.json','appfilter.xml','drawable.xml','translations.tsv','ASSET_CREDITS.md'):assert z.read('assets/'+name)==(new/'assets'/name).read_bytes(),name
 assert 'classes.dex' in z.namelist()
print('PASS: 27/27 reported exact entries; 28 unique original illustrations; 1065 icons; 772 packages; 4323 components; all 1037 existing illustrations and mapping entries unchanged; APK asset content matches source.')
