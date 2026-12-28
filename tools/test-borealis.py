"""Run from the repository root with Python 3 and JDK 17+."""
from pathlib import Path
import tempfile, subprocess, json, xml.etree.ElementTree as ET

base = Path('app/src/main')
assets = base/'assets'
catalog = json.loads((assets/'catalog.json').read_text())
drawables = {p.stem for p in (base/'res/drawable-nodpi').glob('*.webp')}
aliases = dict(line.split('\t') for line in (assets/'mtz_regular.tsv').read_text().splitlines())
mapping = {i.attrib['drawable'] for i in ET.parse(assets/'appfilter.xml').iter('item')}
packages = json.loads((assets/'packages.json').read_text())
fresh = {row['name'] for row in catalog if row['category']=='Borealis 2000'}
assert len(fresh)==2000 and fresh <= mapping and fresh <= set(packages.values())
assert all(aliases[k]==v for k,v in packages.items() if v in fresh)
with tempfile.TemporaryDirectory() as d:
    table = Path(d)/'catalog.tsv'
    table.write_text(''.join(i['name']+'\t'+i['category']+'\n' for i in catalog))
    check = Path(d)/'Scope.java'
    check.write_text('''package io.nexus.retroicons;
import java.nio.file.*;
class Scope {
 public static void main(String[] args) throws Exception {
  for(String row:Files.readAllLines(Paths.get(args[0]))) {
   String id=row.split("\\t")[0];
   for(String prefix:new String[]{"","era2007_","era2010_","era2012_","era2026_","eramono_"})
    if(CategoryGroups.supports(prefix,id))System.out.println(prefix+id);
  }
 }
}''')
    subprocess.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-d',d,
                    str(base/'java/io/nexus/retroicons/CategoryGroups.java'),
                    'tools/tests/TestCategory.java',str(check)],check=True)
    def run(cls):
        return subprocess.check_output(['java','-cp',d,'io.nexus.retroicons.'+cls,str(table)],text=True)
    print(run('TestCategory').strip())
    available = set(run('Scope').splitlines())
hyper = {'erahyper_'+r['name'] for r in json.loads((assets/'hyper_catalog.json').read_text())}
expected = {i.attrib['drawable'] for i in ET.parse(assets/'drawable.xml').iter('item')}
assert available | hyper == expected and len(expected)==15103 and expected<=drawables
assert set(aliases.values())<=available and mapping<=available
for style in ['2007','2010','2012','2026','mono']:
    prefix='era'+style+'_'
    scoped={k:v for k,v in aliases.items() if prefix+v in available}
    assert len(scoped)==len(aliases)-9553
    assert all(prefix+v in drawables for v in scoped.values())
print('PASS 2,000 new designs, seven catalog inventories and MTZ style coverage')
