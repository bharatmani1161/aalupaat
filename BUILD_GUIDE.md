# Cloud build and installation
Use a Linux x86-64 host with JDK 17, Google Android SDK command-line tools, curl, unzip and a writable build directory. Set JAVA_HOME and ANDROID_HOME, and put javac and sdkmanager on PATH. Review Android SDK licensing when prompted by the SDK manager.

```sh
bash scripts/setup-linux.sh
bash scripts/build-linux.sh
.tools/gradle-8.9/bin/gradle :app:assembleDebugAndroidTest
adb devices
.tools/gradle-8.9/bin/gradle :app:connectedDebugAndroidTest
```

The setup script verifies the Gradle distribution digest. The build script runs core and app unit-test tasks, lint, and debug assembly, then prints the APK checksum. Standalone smoke verification requires kotlinc 1.9.23 or 2.0.21 on PATH and runs with `bash scripts/test-core.sh`. The 599 assertions run separately from Gradle JUnit. Dependency downloads require Maven Central, Google's Maven repository and Gradle Plugin Portal. Behind a managed proxy, use its approved Java proxy and trust-store settings. ANDROID_USER_HOME and GRADLE_USER_HOME must be writable. Leave the obsolete ANDROID_PREFS_ROOT unset.

The debug artifact is app/build/outputs/apk/debug/app-debug.apk. Check the hash and use Android SDK Build Tools apksigner verify --verbose before installing. Run `adb -s DEVICE_SERIAL install -r app/build/outputs/apk/debug/app-debug.apk` on an authorized test target. Updates require the same signing key and a compatible version. Preserve private signing material separately. Select a default launcher through Android Home settings. Switch back before uninstalling. See platform/README.md for independent system-image build requirements.

For a local screen-layout sweep after installing on a disposable emulator, run `python3 scripts/emulator-matrix.py emulator-5554 /tmp/aalupaat-screens`. It captures launch-screen PNGs at three widths, two orientations and four font scales, then restores the saved display configuration. Inspect the captured screens and test touch/keyboard navigation separately. A capture alone does not prove accessibility.
