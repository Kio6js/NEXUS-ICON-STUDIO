#!/usr/bin/env bash
set -euo pipefail
: "${ECJ_JAR:?Set ECJ_JAR to ecj-3.37.0.jar}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
python3 - "$ROOT" "$TMP/catalog.tsv" <<'PY'
import json,sys
from pathlib import Path
a=json.loads((Path(sys.argv[1])/'app/src/main/assets/catalog.json').read_text())
Path(sys.argv[2]).write_text(''.join(x['name']+'\t'+x['category']+'\n' for x in a))
PY
mkdir "$TMP/classes"
SRC="$ROOT/app/src/main/java/io/nexus/retroicons"
java -jar "$ECJ_JAR" -8 -proc:none -warn:none -d "$TMP/classes" "$SRC/BackupProfiles.java" "$SRC/BackupArchive.java" "$ROOT/tools/tests/TestBackup.java"
java -cp "$TMP/classes" io.nexus.retroicons.TestBackup "$TMP/catalog.tsv" "$ROOT/app/src/main/res/drawable-nodpi" "$TMP"
python3 - "$TMP" "$ROOT" <<'PY'
import sys,zipfile
from pathlib import Path
base=Path(sys.argv[2])/'app/src/main/res/drawable-nodpi'
for f in Path(sys.argv[1]).glob('*.zip'):
 with zipfile.ZipFile(f) as z:
  assert z.testzip() is None
  assert all(z.read(n)==(base/Path(n).name).read_bytes() for n in z.namelist())
  print(f.name,'every exported WebP byte-identical')
PY
