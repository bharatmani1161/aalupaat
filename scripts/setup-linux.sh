#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set ANDROID_HOME to your Android SDK directory}"
: "${JAVA_HOME:?Set JAVA_HOME to a JDK 17 installation}"
"$JAVA_HOME/bin/javac" -version
sdkmanager --sdk_root="$ANDROID_HOME" 'platforms;android-35' 'build-tools;35.0.0' 'platform-tools'
mkdir -p .tools
archive=$(mktemp)
trap 'rm -f "$archive"' EXIT
curl -fLSs --retry 2 https://services.gradle.org/distributions/gradle-8.9-bin.zip -o "$archive"
echo "d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab  $archive" | sha256sum -c -
unzip -qo "$archive" -d .tools
