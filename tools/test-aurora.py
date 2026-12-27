"""Static checks for the reboot and for unchanged legacy history."""
from pathlib import Path
import sys,zipfile
with zipfile.ZipFile(sys.argv[1]) as apk:
    dex=b''.join(apk.read(n) for n in apk.namelist() if n.endswith('.dex'))
    for tag in [b'AuroraBudget;',b'AuroraArt;',b'Nexus Museum',b'Icon DNA',b'EpochSlider',b'Glint',b'Icon morph',b'1.0.1 Aurora',b'DockLoupe;',b'Classic2007',b'drawBitmapMesh']:
        assert tag in dex,tag
src=next(Path('app/src').rglob('RenaissanceActivity.kt')).read_text()
assert 'versionCode 46' in Path('app/build.gradle').read_text()
for year in ('2007','2010','2012','2026'):
    assert list(Path('app/src/main/res/drawable-nodpi').glob('era'+year+'_ic_phone_camera_uncropped.*'))
assert 'Legacy' in src and '3.4.0" to "Glass dock' in src and '1.0 · 400' in src
print('PASS Aurora code, timeline resources, legacy release history')
