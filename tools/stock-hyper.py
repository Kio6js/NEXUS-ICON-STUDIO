"""Import static Xiaomi app icons and the maker's own silhouette, without global theming."""
from pathlib import Path
import xml.etree.ElementTree as E,zipfile,sys,json,tempfile,subprocess,re
root=Path(__file__).resolve().parents[1]/'app/src/main'
a=root/'assets';x=root/'res/xml';d=root/'res/drawable-nodpi'
source=zipfile.ZipFile(sys.argv[1]); path='res/drawable-xxhdpi/'
raw=[Path(f).stem for f in source.namelist() if f.startswith(path+'com.') and f.endswith('.png') and f.count('/')==2 and 'toggle_bg' not in f]
ids=json.loads((a/'packages.json').read_text())
ids.update({'com.android.contacts':'ic_phone_contacts_uncropped','com.android.phone':'ic_phone_phone_uncropped','com.miui.compass':'ic_phone_compass_uncropped','com.miui.notes':'ic_phone_notes_uncropped','com.miui.calculator':'ic_phone_calculator_uncropped','com.miui.gallery':'ic_phone_photos_uncropped','com.miui.weather2':'ic_phone_weather_uncropped'})
labels={z['name']:z['label'].replace(' · uncropped','') for z in json.loads((a/'catalog.json').read_text())}
cat=[];pk={};names=set();prefix='erahyper_'
with tempfile.TemporaryDirectory(dir=d) as t:
 tmp=Path(t)
 (tmp/'mask.png').write_bytes(source.read(path+'icon_mask.png'))
 for p in raw:
  id=ids.get(p)
  if not id or id in names:id='ic_mi_'+p.lower().replace('.','_')
  names.add(id);pk[p]=id
  f=path+p+'.png'
  label=labels.get(id,p.split('.')[-1].replace('TwelveKeyDialer','Dialer').capitalize())
  cat.append(dict(name=id,label=label,source=f,category='Phone',packages=p))
  (tmp/'icon.png').write_bytes(source.read(f))
  subprocess.run(['magick',tmp/'icon.png','-resize','235x235!',tmp/'mask.png','-compose','DstIn','-composite','-compose','Over','-gravity','center','-background','none','-extent','256x256','-define','webp:lossless=true',tmp/(prefix+id+'.webp')],check=True)
 assert len(names)==len(raw)>60
 for f in d.glob(prefix+'*.webp'):f.unlink()
 for f in tmp.glob('*.webp'):f.replace(d/f.name)
for name,data in [('hyper_catalog',cat),('hyper_packages',pk)]:(a/(name+'.json')).write_text(json.dumps(data))
af=E.Element('resources');seen=set()
def add(pkg,activity,id):
 key='ComponentInfo{'+pkg+'/'+activity+'}'
 if key not in seen:E.SubElement(af,'item',component=key,drawable=id);seen.add(key)
for i in E.parse(a/'appfilter.xml').findall('item'):
 pkg,act=i.get('component')[14:-1].split('/',1)
 if pkg not in pk:continue
 id=pk.get(act,pk[pkg])
 if pkg=='com.android.contacts' and re.search('Dial|CallLog',act):id=pk['com.android.contacts.activities.TwelveKeyDialer']
 add(pkg,act,id)
for p in pk:
 if p.split('.')[-1][0].isupper():continue
 add(p,'',pk[p])
for p,act in [('com.miui.compass','com.miui.compass.CompassActivity'),('com.miui.screenrecorder','com.miui.screenrecorder.activity.ScreenRecorderHomeActivity'),('com.xiaomi.scanner','com.xiaomi.scanner.app.ScanActivity'),('com.android.updater','com.android.updater.MainActivity'),('com.android.providers.downloads.ui','com.android.providers.downloads.ui.DownloadList'),('com.miui.fmradio','com.miui.fmradio.FmRadioActivity')]:
 add(p,act,pk[p])
def write(tree,fn):
 E.indent(tree)
 for dest in [x,a]:E.ElementTree(tree).write(dest/fn,encoding='utf-8',xml_declaration=True)
write(af,'hyper_filter.xml')
picker=E.parse(a/'drawable.xml').getroot()
for e in list(picker):
 if e.get('drawable','').startswith(prefix):picker.remove(e)
for e in list(picker)[::-1]:
 if e.tag=='category' and 'hyper' in e.get('title','').lower():picker.remove(e)
E.SubElement(picker,'category',title='Nexus Hyper 4')
for item in cat:E.SubElement(picker,'item',drawable=prefix+item['name'])
write(picker,'drawable.xml')
m=a/'margins.txt';m.write_text(''.join(l+'\n' for l in m.read_text().splitlines() if not l.startswith(prefix))+''.join(f'{prefix}{n} 10 10 11 11\n' for n in sorted(names)))
print(len(cat),len(seen))
