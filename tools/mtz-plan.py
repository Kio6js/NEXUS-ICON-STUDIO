"""Plan static icon aliases for MIUI/HyperOS. No vendor identity/signature spoofing."""
import json,re,xml.etree.ElementTree as ET
from pathlib import Path
src=Path(__file__).resolve().parents[1]/'app/src/main'
valid=re.compile(r'[A-Za-z0-9_]+(?:\.[A-Za-z0-9_$]+)+\Z')
for mi in (False,True):
 a=src/'assets'
 pk=json.loads((a/('hyper_packages.json' if mi else 'packages.json')).read_text())
 pk={k:v for k,v in pk.items() if valid.fullmatch(k)}
 # Use package fallback; qualify activity only when it needs different art.
 aliases=dict(pk)
 for e in ET.parse(a/('hyper_filter.xml' if mi else 'appfilter.xml')).findall('item'):
  c=e.get('component','').removeprefix('ComponentInfo{').removesuffix('}')
  if '/' not in c:continue
  pkg,act=c.split('/',1);icon=e.get('drawable')
  if not valid.fullmatch(pkg):continue
  if pkg not in aliases:aliases[pkg]=icon
  if act.startswith('.'):act=pkg+act
  if icon!=aliases[pkg] and valid.fullmatch(act) and act.startswith(pkg+'.'):
   aliases.setdefault(act,icon)
 for k,v in aliases.items():
  assert (src/'res/drawable-nodpi'/((('erahyper_' if mi else '')+v)+'.webp')).is_file(),(k,v)
 (a/('mtz_hyper.tsv' if mi else 'mtz_regular.tsv')).write_text(''.join(f'{k}\t{v}\n' for k,v in sorted(aliases.items())))
 print('MTZ',mi,len(aliases),len(set(aliases.values())))
