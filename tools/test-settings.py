from pathlib import Path
import re
d=Path(__file__).resolve().parents[1]/'app/src/main'
k=next(d.rglob("RenaissanceActivity.kt")).read_text()
a=next(d.rglob("MainActivity.java")).read_text()
dest=set(re.findall(r'Triple\("[^"]+","[^"]+","([^"]+)"\)',k[k.index('private fun Settings()'):k.index('private fun Choice(')]))
routes=set(re.findall(r'"([a-z]+)" -> [A-Z]',k[k.index('when(route)'):k.index('else -> Home()')]))
compose=set(re.findall(r'"([a-z]+)"',k[k.index('if(dest in listOf'):k.index('))go(dest)')]))
extra=set(re.findall(r'"([a-z]+)"',a.split('String[] EXTRA={')[1].split('};')[0]))
implemented=set(re.findall(r'case "([a-z]+)":',a.split('private void buildExtra(')[1].split('private void brandPage')[0]))
assert extra<=implemented
assert len(dest)>=19
for name in sorted(dest):
 if name in compose: assert name in routes,name
 else: assert name in extra or name=='backup',name
assert 'if(data==null||!era.equals(data.era))synchronized(CATALOG_LOCK)' in a
assert 'new Icon(a.getJSONObject(i),this,era)' in a
assert 'StudioPrefs.era(c)' in next(d.rglob('BackupExporter.java')).read_text()
print('PASS settings routing and era cache guards',len(dest),sorted(dest))
