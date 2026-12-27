set -eu
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
echo 'package io.nexus.retroicons; final class StudioPrefs {static int number(android.content.Context c,String key,int d,int max){return d;}}' > "$out/StudioPrefs.java"
android="$ANDROID_HOME/platforms/android-35/android.jar"
java -jar "$ECJ_JAR" -8 -proc:none -warn:none -cp "$android" -d "$out" "$out/StudioPrefs.java" app/src/main/java/io/nexus/retroicons/PrismStyle.java tools/tests/TestPrism.java
java -cp "$out:$android" io.nexus.retroicons.TestPrism
