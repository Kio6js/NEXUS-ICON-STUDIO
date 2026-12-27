import pathlib,base64,os,re,io,zipfile
def apply(raw,root):
 if len(raw)>40960:raise ValueError('ZIP too large')
 with zipfile.ZipFile(io.BytesIO(raw)) as z:
  seen=set(); files=[]
  if len(z.infolist())>100:raise ValueError('Too many entries')
  for e in z.infolist():
   if e.is_dir():continue
   if not re.fullmatch(r'app/src/main/(?:java|kotlin)/io/nexus/retroicons/(?:[A-Za-z0-9_]+/)*[A-Za-z0-9_]+\.(?:kt|java)',e.filename):raise ValueError('Unsupported source path')
   dst=root/e.filename
   if dst.resolve()!=dst or dst in seen or e.file_size>524288:raise ValueError('Invalid entry')
   seen.add(dst);files.append((dst,z.read(e).decode('utf-8')))
  if not files or sum(len(s) for _,s in files)>2097152:raise ValueError('Invalid patch size')
  for p,s in files:p.parent.mkdir(parents=True,exist_ok=True);p.write_text(s)
if __name__=='__main__':
 root=pathlib.Path.cwd().resolve()
 apply(base64.b64decode(os.environ['PATCH'],validate=True),root)
 p=root/'app/build.gradle';s=p.read_text()
 s=re.sub(r'versionCode [0-9]+','versionCode '+str(1000+int(os.environ['GITHUB_RUN_NUMBER'])),s)
 p.write_text(s)
