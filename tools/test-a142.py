from pathlib import Path
import zipfile,sys,json,xml.etree.ElementTree as ET
rows=[x.split('|') for x in Path(__file__).with_name('a142-331.txt').read_text().splitlines()]
with zipfile.ZipFile(sys.argv[1]) as host:
 for style in ('original','2007','2010','2012','2026','mono','hyper'):
  prefix='hyper_' if style=='hyper' else ''
  packages=json.loads(host.read('assets/'+prefix+'packages.json'))
  mtz=dict(x.split('\t') for x in host.read('assets/mtz_'+('hyper' if prefix else 'regular')+'.tsv').decode().splitlines())
  with zipfile.ZipFile(sys.argv[1] if style=='original' else Path(sys.argv[2])/(style+'.apk')) as z:
   items={i.get('component'):i.get('drawable') for i in ET.fromstring(z.read('assets/appfilter.xml')).iter('item')}
   picker={i.get('drawable') for i in ET.fromstring(z.read('assets/drawable.xml')).iter('item')}
   for label,component,icon,*_ in rows:
    pkg=component.split('/')[0]
    assert items['ComponentInfo{'+component+'}']==packages[pkg]==mtz[pkg]==icon and icon in picker,(label,style)
   print(style,'PASS',len(rows))
