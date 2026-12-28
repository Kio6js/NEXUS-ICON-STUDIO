"""Static checks for the reboot and for unchanged legacy history."""
from pathlib import Path
import sys,zipfile
with zipfile.ZipFile(sys.argv[1]) as apk:
    dex=b''.join(apk.read(n) for n in apk.namelist() if n.endswith('.dex'))
    for tag in [b'AuroraBudget;',b'AuroraArt;',b'Nexus Museum',b'Icon DNA',b'EpochSlider',b'Glint',b'Icon morph',b'2.0.2 Borealis',b'DockLoupe;',b'Classic2007',b'DockRail',b'ExploreEnd',b'drawBitmapMesh']:
        assert tag in dex,tag
src=next(Path('app/src').rglob('RenaissanceActivity.kt')).read_text()
assert 'versionCode 50' in Path('app/build.gradle').read_text()
for year in ('2007','2010','2012','2026'):
    assert list(Path('app/src/main/res/drawable-nodpi').glob('era'+year+'_ic_phone_camera_uncropped.*'))
assert 'Legacy' in src and '3.4.0" to "Glass dock' in src and '1.0 · 400' in src
print('PASS Aurora code, timeline resources, legacy release history')

import re
names=re.findall(r'"([a-z_]+)"',src.split('val symbols=remember{listOf(')[1].split(')')[0])
assert len(names)==len(set(names))==12
for n in names:
    assert Path('app/src/main/res/drawable-nodpi/era2007_ic_phone_'+n+'_uncropped.webp').is_file(),n
assert 'if(vintage) Classic2007() else Box' in src
assert '1.0.1   /   Aurora' in src and '1.0.2   /   Aurora' in src
print('PASS Classic desktop resources, dock exclusion and hotfix history')
