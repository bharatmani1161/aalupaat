#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export PATH="$PWD/.tools/gradle-8.9/bin:$PATH"
command -v gradle >/dev/null || { echo 'Install Gradle 8.9, JDK 17 and Android SDK 35 first.'; exit 1; }
gradle --no-daemon :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
apk=app/build/outputs/apk/debug/app-debug.apk
test -s "$apk"
sha256sum "$apk"
