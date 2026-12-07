# 2026-12-07 — Cloud launcher runs

| Run | Observed result |
| --- | --- |
| 47772153172 / Preview 0.9 | Job success, build/lint/tests and APK verification steps success |
| 47775481736 / Desktop 0.10 | Job success, build/lint/tests and APK verification steps success |
| 47776058894 / Linux Desktop 0.11 | In progress when recorded; do not claim APK yet |
| Physical Redmi 9i and emulator for these candidates | Not tested |

Instrumentation APK compilation is not instrumentation execution. No claims of Android OS image compatibility, replaced MIUI controls, or performance verified. The independent Foundation CI was still failing on SDK provisioning in prior runs; the dedicated launcher workflow uses setup-android v4.

---

# Engineering verification · 2026-12-06
Debian 13 cloud host, 3 visible cores, cgroup quota of 2 CPU cores and 8 GiB memory, 7.5 GiB free at audit time. No /dev/kvm. OpenJDK 21 runtime preinstalled. Downloaded JDK 17, checksum-verified Gradle 8.9, Android platform 35, build tools 35.0.0, platform tools and emulator.

| Verification | Observed result |
|---|---|
| Unmodified v0.5 Kotlin smoke program | 599 assertions passed in one JVM program |
| Unmodified core JUnit | 4 methods passed |
| Updated core Kotlin smoke program | 599 assertions passed |
| Updated core JUnit | 11 methods passed, including 7 filesystem integration/fault tests |
| Windows toolkit PowerShell logic on Linux | 4 simulated-ADB integration tests passed under PowerShell 7.4.13 |
| Source resources | XML parsing, string-key parity, format arguments and Kotlin resource references checked |
| Physical Android and Windows 11 hardware | No physical tests executed |
| Full AOSP | Checkout/build not attempted on this disk |

Host compiler for independent smoke and JUnit was Kotlin 1.9.23 from Gradle 8.9 with JUnit 4.13.2. The app build pins Kotlin 2.0.21. The original “599” count includes boundary sweeps. It is not a count of distinct workflows. Local integrity tests exercise real temporary files. The ADB fixture verifies arguments, authorization gating, consent, binary stdout and crash export. It does not establish Windows USB or Android device behavior.

The untouched archive was also compiled with JDK 17, Kotlin 2.0.21, Gradle 8.9 and SDK 35. Its :app:assembleDebug and :core:test tasks succeeded. The updated debug APK and Android test APK compiled. The updated Gradle XML reports 11 JUnit methods, zero failures, zero errors, zero skipped. The application contains a DEX file, compiled manifest and compiled resources; ZIP CRC validation and apksigner v2 verification passed. aapt reports org.aalupaat.home, minimum API 29 and target API 35. AndroidX adds a package-specific signature permission for non-exported receivers to the merged manifest.

Input archive CRC verification passed for all members. All 58 source files decoded as UTF-8. Input SHA-256 is `313a22faa3fb2f7bb39e6f9106b15d6c29c9a19541fcf3b5aa6b4553bbb43d28`. The application version was bumped to 0.6.0-alpha and the release target remains a debug launcher. The standalone provider is deliberately local, and focus sessions expire across reboot. Lint initially flagged the icon producer, mutable path state and backup configuration. Icon updates now run in a lifecycle-aware Compose effect, path state uses a read-only interface, and the manifest explicitly excludes backup.

The final direct Gradle run passed :core:test, :app:testDebugUnitTest, :app:assembleDebug, :app:assembleDebugAndroidTest and :app:lintDebug. The app unit-test task has no test sources. Lint reported zero errors and seven available-version warnings for pinned AndroidX and Android test dependencies. No lint baseline or suppression was used to close the icon issue.

## API 29 emulator
Software x86 emulation reached boot completion with explicit ext4 userdata. Android installed both the application and instrumentation APKs. The activity launch wait timed out. A real screencap showed the Android System UI ANR dialog, and the crash buffer also showed a stock DownloadsProvider SQLite failure. The Compose instrumentation run did not yield a verified pass in this environment. Launcher interaction, screen matrix, keyboard, rotation, TalkBack, USB and performance measurements remain open. The diagnostic PNG records the emulator failure and does not show the launcher.

The AndroidJUnitRunner reached HomeSmokeTest and printed one progress dot before the host terminated it at 240 seconds (exit 124). There was no final runner summary. No instrumentation pass count is recorded.
