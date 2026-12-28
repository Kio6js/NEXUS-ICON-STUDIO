"""Reconstruct all six signed packs using byte streams from the actual host APK."""
import subprocess,re,sys,zipfile,hashlib,pathlib,os,xml.etree.ElementTree as ET
apk=pathlib.Path(sys.argv[1]).resolve()
sdk=pathlib.Path(sys.argv[2]).resolve()
out=pathlib.Path(sys.argv[3]).resolve();out.mkdir(parents=True,exist_ok=True)
b=sdk/'build-tools/35.0.0'
root=pathlib.Path(__file__).resolve().parents[1]
dump=subprocess.check_output([str(b/'aapt2'),'dump','resources',str(apk)],text=True)
keys=dict(re.findall(r'drawable/(era(?:2007|2010|2012|2026|hyper|mono)_\w+)\n\s+\(nodpi\) \(file\) (\S+)',dump))
assert len(keys)==7598,len(keys)
(out/'ids').write_text(''.join(f'{k}={v}\n' for k,v in keys.items()))
subprocess.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-d',str(out),str(root/'app/src/main/java/io/nexus/retroicons/PackWriter.java'),str(root/'tools/tests/TestPackWriter.java')],check=True)
subprocess.run(['java','-cp',str(out),'io.nexus.retroicons.TestPackWriter',str(apk),str(out)],check=True)
with zipfile.ZipFile(apk) as app:
 original={i.get('component'):i.get('drawable') for i in ET.fromstring(app.read('assets/appfilter.xml')).iter('item')}
 for style in ('2007','2010','2012','2026','hyper','mono'):
  p=out/f'{style}.apk'
  built=root/'build/style-packs'/f'Nexus_{style}.apk'
  if built.exists():assert hashlib.sha256(p.read_bytes()).digest()==hashlib.sha256(built.read_bytes()).digest()
  subprocess.run([str(b/'apksigner'),'verify',str(p)],check=True)
  subprocess.run([str(b/'zipalign'),'-c','-P','16','4',str(p)],check=True)
  with zipfile.ZipFile(p) as pack:
   mapping={i.get('component'):i.get('drawable') for i in ET.fromstring(pack.read('assets/appfilter.xml')).iter('item')}
   if style=="hyper":
    import json
    mi=ET.fromstring(pack.read("assets/appfilter.xml"))
    assert len(mapping)>400 and all(e.tag=="item" for e in mi)
    assert mapping=={i.get("component"):i.get("drawable") for i in ET.fromstring(app.read("assets/hyper_filter.xml")).iter("item") if not i.get("component").endswith("/}")}
    allowed=json.loads(app.read("assets/hyper_packages.json"))
    assert all(k[14:].split("/")[0] in allowed for k in mapping)
    assert not any("fallback_retro" in n for n in pack.namelist())
   else:assert mapping=={k:v for k,v in original.items() if not v.startswith(('ic_aurora_','ic_borealis_'))} and len(mapping)==5352
   picker={i.get('drawable') for i in ET.fromstring(pack.read('assets/drawable.xml')).iter('item')}
   assert len(picker)==(73 if style=="hyper" else 1505)
   images={pathlib.Path(n).stem:n for n in pack.namelist() if n.endswith('.webp')}
   assert set(images)==picker and set(mapping.values())<=picker
   for name,n in images.items():
    assert pack.read(n)==app.read(keys[f'era{style}_{name}'])
   if style=="hyper":
    assert picker==set(allowed.values())
    assert all(pack.read(images[n])!=app.read(keys['eramono_'+n]) for n in picker if 'eramono_'+n in keys)
  print('PASS signed reconstruction and static mappings:',style,flush=True)
