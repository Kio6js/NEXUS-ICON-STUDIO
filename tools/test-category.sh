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
java -jar "$ECJ_JAR" -8 -proc:none -warn:none -d "$TMP/classes" "$ROOT/app/src/main/java/io/nexus/retroicons/CategoryGroups.java" "$ROOT/tools/tests/TestCategory.java"
java -cp "$TMP/classes" io.nexus.retroicons.TestCategory "$TMP/catalog.tsv"
