#!/usr/bin/env bash
set -euo pipefail
: "${ECJ_JAR:?Set ECJ_JAR}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
mkdir "$TMP/classes"
java -jar "$ECJ_JAR" -8 -proc:none -warn:none -d "$TMP/classes" "$ROOT/app/src/main/java/io/nexus/retroicons/MigrationArchive.java" "$ROOT/tools/tests/TestMigration.java"
java -cp "$TMP/classes" io.nexus.retroicons.TestMigration
