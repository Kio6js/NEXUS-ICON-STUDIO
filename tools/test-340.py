"""Run from the root with a packaged Studio APK as argument."""
from pathlib import Path
from zipfile import ZipFile
import sys
ui=next(Path('app/src').rglob('RenaissanceActivity.kt')).read_text()
assert 'DevEntry(' not in ui and 'devMatch' not in ui
assert ui.count('go("dev")')==1 and 'logoTaps>=7' in ui
assert 'intro.setOnClickListener{dismiss()}' in ui
with ZipFile(sys.argv[1]) as apk:
    dex=b''.join(apk.read(n) for n in apk.namelist() if n.endswith('.dex'))
    for marker in (b'GlassBottomBarKt;',b'NexusTabMotion;',b'GlasmioNavigationBar',b'StudioSplash;',b'3.4.0'):
        assert marker in dex,marker
    for name in ('NOTICE.txt','LICENSE','THIRD_PARTY_NOTICES.md'):
        assert apk.read('assets/glass-dock/'+name)
print('PASS: navigation and opening animation markers, notices, hidden route structure')
