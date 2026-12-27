"""Generate offline icon-only MTZ from exactly the same mapping plan as the Android exporter."""
from pathlib import Path
import io,sys,zipfile,xml.etree.ElementTree as ET
from PIL import Image,ImageChops
root=Path(__file__).resolve().parents[1]/'app/src/main'
out=Path(sys.argv[1]);out.mkdir(exist_ok=True,parents=True)
styles={'retro':('', 'Nexus Retro'), 'hyper':('erahyper_','Nexus Hyper 4'),'mono':('eramono_','Nexus Nothing Mono')}
for key in sys.argv[2:] or styles:
 prefix,label=styles[key]
 plan=dict(line.split('\t') for line in (root/'assets'/f'mtz_{"hyper" if key=="hyper" else "regular"}.tsv').read_text().splitlines())
 dest=out/(label.replace(' ','_')+'.mtz')
 preview=Image.new('RGB',(640,480),'#242735')
 desc=ET.Element('MIUI-Theme')
 for k,v in [('title',label),('author','Kiyarash Farhid'),('designer','Kiyarash Farhid'),('version','3.1.0'),('uiVersion','14'),('description','Nexus icons')]:ET.SubElement(desc,k).text=v
 data=io.BytesIO()
 cache={}
 with zipfile.ZipFile(data,'w',zipfile.ZIP_DEFLATED,compresslevel=1) as inner:
  for alias,id in plan.items():
   if id not in cache:
    im=Image.open(root/'res/drawable-nodpi'/f'{prefix}{id}.webp').convert('RGBA')
    if len(cache)<12:
     i=len(cache);icon=im.resize((120,120),Image.Resampling.LANCZOS)
     preview.paste(icon,(20+(i%4)*156,20+(i//4)*149),icon)
    img=io.BytesIO();im.save(img,'PNG');cache[id]=img.getvalue()
   inner.writestr('res/drawable-xxhdpi/'+alias+'.png',cache[id])
 jpeg=io.BytesIO();preview.save(jpeg,'JPEG',quality=90)
 with zipfile.ZipFile(dest,'w',zipfile.ZIP_DEFLATED,compresslevel=1) as z:
  z.writestr('description.xml',ET.tostring(desc,encoding='utf-8',xml_declaration=True))
  z.writestr('icons',data.getvalue())
  z.writestr('preview/preview_icons_0.jpg',jpeg.getvalue())
 with zipfile.ZipFile(dest) as z:
  assert z.testzip() is None
  assert set(z.namelist())=={'description.xml','icons','preview/preview_icons_0.jpg'}
  with zipfile.ZipFile(io.BytesIO(z.read('icons'))) as inner:
   assert inner.testzip() is None
   assert len(inner.namelist())==len(plan)
   for alias,id in plan.items():
    raw=inner.read('res/drawable-xxhdpi/'+alias+'.png')
    assert raw==cache[id]
    assert Image.open(io.BytesIO(raw)).size==(256,256)
 print('PASS',dest.name,len(plan),'aliases',len(cache),'distinct sources',dest.stat().st_size,flush=True)
