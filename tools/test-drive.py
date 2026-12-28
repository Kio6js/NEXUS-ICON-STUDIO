"""Static checks for navigation wiring and packaged animation code."""
from pathlib import Path
import sys,zipfile
ui=next(Path('app/src').rglob('RenaissanceActivity.kt')).read_text()
home=ui.split('private fun Home(){')[1].split('private fun Library()')[0]
assert 'TextButton(' not in home and home.count('QuickTile(')==8
assert 'TimeConsole(' not in home and 'travel(true)' not in home
assert ui.count('travel(true)')==1
assert 'Travel to 2007' not in ui and 'Time Machine' not in ui
assert 'travel(true)' not in ui.split('Page("Release Vault"){')[1]
assert 'Time Drive' not in Path('README.md').read_text()
assert 'if(page==-1)travel(false)' in ui and 'currentYear,true){travel(false)}' in ui
assert 'if(transit!=null || vintage==past)return' in ui
assert 'motionOK && StudioPrefs.performance' in ui
assert '2.0.0   /   Borealis' in ui
with zipfile.ZipFile(sys.argv[1]) as z:
    dex=b''.join(z.read(n) for n in z.namelist() if n.endswith('.dex'))
    for tag in [b'TimeDriveKt;',b'TimeTransit',b'TimeConsole',b'Back to the future',b'2.0.2 Borealis']:
        assert tag in dex,tag
print('PASS home tiles and navigation')
