set -eu
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
java -jar "$ECJ_JAR" -8 -proc:none -warn:none -d "$out" app/src/main/java/io/nexus/retroicons/DockGeometry.java tools/tests/TestDock.java
java -cp "$out" io.nexus.retroicons.TestDock
