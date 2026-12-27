#!/usr/bin/env bash
set -euo pipefail
: "${ECJ_JAR:?Set ECJ_JAR}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
# Small JVM-only Context/AssetManager adapters for the translator tests; not compiled into the app.
mkdir -p "$TMP/android/content/res" "$TMP/classes"
cat > "$TMP/android/content/Context.java" <<'JAVA'
package android.content;
import java.io.File;
import android.content.res.AssetManager;
public class Context {
 private final AssetManager a; public Context(File path){a=new AssetManager(path);}
 public AssetManager getAssets(){return a;}
}
JAVA
cat > "$TMP/android/content/res/AssetManager.java" <<'JAVA'
package android.content.res;
import java.io.*;
public class AssetManager {
 private final File path;public AssetManager(File p){path=p;}
 public InputStream open(String name)throws IOException{return new FileInputStream(new File(path,name));}
}
JAVA
SRC="$ROOT/app/src/main/java/io/nexus/retroicons"
java -jar "$ECJ_JAR" -8 -proc:none -warn:none -d "$TMP/classes" "$TMP/android/content/Context.java" "$TMP/android/content/res/AssetManager.java" "$SRC/ThemeProfile.java" "$SRC/DeviceTheme.java" "$SRC/UiStrings.java" "$ROOT/tools/tests/TestDeviceTheme.java" "$ROOT/tools/tests/TestLocalization.java"
java -cp "$TMP/classes" io.nexus.retroicons.TestDeviceTheme
python3 - "$ROOT" "$TMP/catalog-labels.txt" <<'PY2'
import json,sys
from pathlib import Path
a=json.loads((Path(sys.argv[1])/'app/src/main/assets/catalog.json').read_text())
Path(sys.argv[2]).write_text(''.join(i['label']+'\n' for i in a))
PY2
java -cp "$TMP/classes" io.nexus.retroicons.TestLocalization "$ROOT/app/src/main/assets" "$TMP/catalog-labels.txt"
