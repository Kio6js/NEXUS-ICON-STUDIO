from pathlib import Path
import zipfile,struct,hashlib,sys
root=Path(__file__).resolve().parents[1]/'app/src/main'
for year in (sys.argv[2:] or ["2007","2010","2012","2026","hyper","mono"]):
 p=Path(sys.argv[1])/f'Nexus_{year}.apk'
 raw=p.read_bytes()
 with zipfile.ZipFile(p) as z, (root/'assets'/f'{year}.idx').open('wb') as o:
  entries=[e for e in z.infolist() if e.filename.endswith('.webp')]
  assert len(entries)==(73 if year=="hyper" else 1505)
  o.write(hashlib.sha256(raw).digest())
  pos=0
  for e in sorted(entries,key=lambda e:e.header_offset):
   i=e.header_offset; start=i+30+sum(struct.unpack_from('<HH',raw,i+26));id=Path(e.filename).stem
   src=(root/'res/drawable-nodpi'/f'era{year}_{id}.webp').read_bytes()
   assert raw[start:start+len(src)]==src
   o.write(struct.pack('>I',start-pos)+raw[pos:start]+struct.pack('>H',len(id))+id.encode())
   pos=start+len(src)
  o.write(struct.pack('>I',len(raw)-pos)+raw[pos:])
