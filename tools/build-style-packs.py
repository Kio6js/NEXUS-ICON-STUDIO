#!/usr/bin/env python3
"""Build independent launcher-discoverable packs. Signing is performed separately."""
import sys,pathlib, shutil, subprocess, os, xml.etree.ElementTree as ET
from concurrent.futures import ThreadPoolExecutor
root=pathlib.Path(__file__).resolve().parents[1]
src=root/'app/src/main'
sdk=pathlib.Path(os.environ['ANDROID_HOME'])
aapt=sdk/'build-tools/35.0.0/aapt2'
jar=sdk/'platforms/android-35/android.jar'
out=root/'build/style-packs';out.mkdir(parents=True,exist_ok=True)
labels={'2007':'Nexus Glass 2007','2010':'Nexus Leather 2010','2012':'Nexus Steel 2012','2026':'Nexus Prism 2026','hyper':'Nexus Hyper 4','mono':'Nexus Nothing Mono'}
def run(*args): subprocess.run([str(x) for x in args],check=True,stdout=subprocess.DEVNULL)
def pack(style):
 d=out/style
 if d.exists(): shutil.rmtree(d)
 res=d/'res';draw=res/'drawable-nodpi';xml=res/'xml';assets=d/'assets'
 for x in (draw,xml,assets):x.mkdir(parents=True,exist_ok=True)
 prefix='era'+style+'_'
 files=list((src/'res/drawable-nodpi').glob(prefix+'*.webp'));assert len(files)==(73 if style=="hyper" else 1505),(style,len(files))
 names=set()
 for f in files:
  name=f.name.removeprefix(prefix);names.add(pathlib.Path(name).stem);shutil.copyfile(f,draw/name)
 for f in (src/'res/drawable-nodpi').glob('pack_logo.png' if style=='hyper' else '*.png'):shutil.copyfile(f,draw/f.name)
 af=ET.parse(src/'res/xml'/('hyper_filter.xml' if style=='hyper' else 'appfilter.xml'))
 if style!='hyper':
  for entry in af.findall('item'):
   if entry.get('drawable','').startswith(('ic_aurora_','ic_borealis_')):af.getroot().remove(entry)
 items=af.findall('item');assert len(items)==(507 if style=="hyper" else 5352)
 if style=='hyper':
  for i in items:
   if i.attrib['component'].endswith('/}'):af.getroot().remove(i)
  items=af.findall('item')
 assert all(i.attrib['drawable'] in names for i in items)
 af.write(xml/'appfilter.xml',encoding='utf-8',xml_declaration=True)
 shutil.copyfile(xml/'appfilter.xml',assets/'appfilter.xml')
 # Original categories and only this pack's 1505 drawable IDs.
 original=ET.parse(src/'res/xml/drawable.xml').getroot()
 picker=ET.Element('resources');cat=None;count=0
 for item in original:
  if style=='hyper':break
  if item.tag=='category':cat=item.attrib['title']
  elif item.tag=='item' and item.attrib.get('drawable') in names:
   if cat is not None:ET.SubElement(picker,'category',{'title':cat});cat=None
   ET.SubElement(picker,'item',item.attrib);count+=1
 if style=='hyper':
  ET.SubElement(picker,'category',title=labels[style])
  for n in sorted(names):ET.SubElement(picker,'item',drawable=n);count+=1
 assert count==len(files),(style,count)
 ET.ElementTree(picker).write(xml/'drawable.xml',encoding='utf-8',xml_declaration=True)
 shutil.copyfile(xml/'drawable.xml',assets/'drawable.xml')
 for fn in ('ASSET_CREDITS.md','LAWNICONS-NOTICE.txt','Apache-2.0.txt','GPL-3.0.txt','NOTICE.txt'):shutil.copyfile(src/'assets'/fn,assets/fn)
 (d/'AndroidManifest.xml').write_text(f'''<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="io.nexus.retroicons.era{style}" android:versionCode="43" android:versionName="3.3.1">
 <uses-sdk android:minSdkVersion="23" android:targetSdkVersion="34"/>
 <application android:allowBackup="false" android:icon="@drawable/pack_logo" android:label="{labels[style]}" android:theme="@android:style/Theme.Material.NoActionBar">
 <activity android:name="io.nexus.era.EraInfo" android:exported="true">
 <intent-filter><action android:name="org.adw.ActivityStarter.THEMES"/><category android:name="android.intent.category.DEFAULT"/></intent-filter>
 <intent-filter><action android:name="org.adw.launcher.THEMES"/><action android:name="com.teslacoilsw.launcher.THEME"/><action android:name="com.novalauncher.THEME"/><action android:name="com.anddoes.launcher.THEME"/><action android:name="com.gau.go.launcherex.theme"/><category android:name="android.intent.category.DEFAULT"/></intent-filter>
 <intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter>
 <intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="com.anddoes.launcher.THEME"/><category android:name="com.teslacoilsw.launcher.THEME"/><category android:name="com.novalauncher.THEME"/><category android:name="org.adw.launcher.THEMES"/></intent-filter>
 </activity><meta-data android:name="org.adw.launcher.THEMES" android:resource="@xml/appfilter"/>
 </application></manifest>''')
 run(aapt,'compile','--dir',res,'-o',d/'res.zip')
 run(aapt,'link','-I',jar,'-A',assets,'--manifest',d/'AndroidManifest.xml','-o',d/'raw.apk',d/'res.zip')
 import zipfile
 with zipfile.ZipFile(d/'raw.apk','a') as z:z.write(out/'classes.dex','classes.dex')
 print('PASS',style,len(names),len(items),count,flush=True)
with ThreadPoolExecutor(max_workers=3) as pool:list(pool.map(pack,sys.argv[1:] or labels))
