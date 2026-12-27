#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
apk=${APK:-app/build/outputs/apk/release/app-release-unsigned.apk}
python3 tools/verify-compose-apk.py "$apk"
python3 - "$apk" <<'PY'
from zipfile import ZipFile
from xml.etree import ElementTree as ET
import sys
with ZipFile(sys.argv[1]) as z:
 assert not any(n.endswith(('.apk','.mp4')) for n in z.namelist())
 assert {n for n in z.namelist() if n.endswith('.idx')}=={'assets/'+k+'.idx' for k in ['2007','2010','2012','2026','hyper','mono']}
 a=[x.get('drawable') for x in ET.fromstring(z.read('assets/drawable.xml')).iter('item')]
 assert len(a)==len(set(a))==13103
 dex=b''.join(z.read(n) for n in z.namelist() if n.endswith('.dex'))
 for k in [b'PinBoard',b'updateShortcuts',b'requestPinShortcut',b'NexusOrbitKt',b'JavaEraView',b'catalogMetadata']: assert k in dex,k
 assert b'LauncherEdition' in dex and b'PackWriter' in dex
 assert b'GalaxyPreviewActivity' not in dex and b'PrankRules' not in dex
 print('PASS six deduplicated launcher indexes, no prank media or embedded APKs, 13103 picker entries, shortcut actions, cached catalog and Orbit')
PY
