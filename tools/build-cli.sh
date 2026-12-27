#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
if ! command -v gradle >/dev/null; then
  echo 'Gradle 8.9, JDK 17, Android SDK 35 and Compose dependencies are required.' >&2
  exit 2
fi
gradle --no-daemon :app:assembleRelease
printf 'Unsigned Compose release: %s\n' "$ROOT/app/build/outputs/apk/release/app-release-unsigned.apk"
