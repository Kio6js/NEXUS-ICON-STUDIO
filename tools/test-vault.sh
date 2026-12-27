#!/usr/bin/env bash
set -euo pipefail
: "${ECJ_JAR:?Set ECJ_JAR}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
java -jar "$ECJ_JAR" -8 -proc:none -warn:none -d "$TMP" "$ROOT/app/src/main/java/io/nexus/retroicons/VaultCodec.java" "$ROOT/tools/tests/TestVault.java"
java -cp "$TMP" io.nexus.retroicons.TestVault
