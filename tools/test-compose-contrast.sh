#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
SRC="$ROOT/app/src/main/java/io/nexus/retroicons"
: "${ECJ_JAR:?Set ECJ_JAR}"
java -jar "$ECJ_JAR" -8 -proc:none -warn:none -d "$TMP" "$SRC/ThemeProfile.java" "$SRC/ReadableColors.java" "$ROOT/tools/tests/TestReadableColors.java"
java -cp "$TMP" io.nexus.retroicons.TestReadableColors
# Reject a recurrence of unscoped custom Surface text.
python3 - "$ROOT/app/src/main/kotlin/io/nexus/retroicons/RenaissanceActivity.kt" <<'PY'
import re,sys
s=open(sys.argv[1]).read()
for m in re.finditer(r'\bSurface\(',s):
    header=s[m.start():s.index('{',m.start())]
    assert 'contentColor=' in header, f'Unscoped Surface: {header}'
assert 'LocalContentColor provides mainInk()' in s
assert 'onSecondaryContainer=mainInk(neutralContainer)' in s
assert 'PageHeading(title,screen' in s
print('PASS: all custom Compose surfaces declare their own content color; global content color and fixed headers.')
PY
