#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
kotlinc core/src/main/kotlin/org/aalupaat/core/*.kt testing/CoreSmoke.kt -include-runtime -d "$tmp/core.jar"
java -jar "$tmp/core.jar"
