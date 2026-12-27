#!/usr/bin/env bash
# Optional, independently selectable launcher resource packs. Build from the project root.
set -eu
B="$ANDROID_HOME/build-tools/35.0.0"
JAR="$ANDROID_HOME/platforms/android-35/android.jar"
M=app/src/main
OUT=build/editions
mkdir -p "$OUT"
if command -v javac >/dev/null; then javac --release 8 -cp "$JAR" -d "$OUT" tools/EraInfo.java
else java -jar "$ECJ_JAR" -8 -proc:none -cp "$JAR" -d "$OUT" tools/EraInfo.java; fi
"$B/d8" --min-api 23 --lib "$JAR" --output "$OUT" "$OUT/io/nexus/era/EraInfo.class"
for y in ${EDITIONS:-2007 2010 2012 2026 hyper mono}; do
 label="Nexus Retro $y"; if [ "$y" = hyper ]; then label="Nexus Hyper 4"; elif [ "$y" = mono ]; then label="Nexus Mono"; fi
 d="$OUT/$y"
 mkdir -p "$d/res/drawable-nodpi" "$d/res/xml" "$d/assets"
 for src in "$M"/res/drawable-nodpi/era${y}_*.webp; do
  cp "$src" "$d/res/drawable-nodpi/${src##*/era${y}_}"
 done
 cp "$M"/res/drawable-nodpi/*.png "$d/res/drawable-nodpi/"
 cp "$M"/res/xml/{appfilter,drawable}.xml "$d/res/xml/"
 cp "$M"/assets/{appfilter.xml,drawable.xml,ASSET_CREDITS.md,LAWNICONS-NOTICE.txt,Apache-2.0.txt,GPL-3.0.txt,NOTICE.txt} "$d/assets/"
 sed -n '/<activity android:name=".MainActivity"/,/<action android:name="com.teslacoilsw.launcher.PICK_ICON"/p' "$M/AndroidManifest.xml" | head -n -2 | sed '1d' >"$d/intents"
 cat >"$d/AndroidManifest.xml" <<EOF
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="io.nexus.retroicons.era$y" android:versionCode="31" android:versionName="2.1.0">
<uses-sdk android:minSdkVersion="23" android:targetSdkVersion="34"/>
<application android:allowBackup="false" android:icon="@drawable/pack_logo" android:label="$label">
<activity android:name="io.nexus.era.EraInfo" android:exported="true" android:theme="@android:style/Theme.Material.NoActionBar">
$(cat "$d/intents")
</activity>
<meta-data android:name="org.adw.launcher.THEMES" android:resource="@xml/appfilter"/>
</application></manifest>
EOF
 "$B/aapt2" compile --dir "$d/res" -o "$d/res.zip"
 "$B/aapt2" link -I "$JAR" -A "$d/assets" --manifest "$d/AndroidManifest.xml" -o "$d/raw.apk" "$d/res.zip"
(cd "$OUT" && zip -q "$y/raw.apk" classes.dex)
 "$B/zipalign" -f 4 "$d/raw.apk" "$OUT/Nexus_$y.apk"
done
