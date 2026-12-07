# Release gates
1. Pure JVM checks: run scripts/test-core.sh.
2. Cloud Android build: install JDK 17, Gradle 8.9, Android SDK 35 and run scripts/build-linux.sh. No GitHub required.
3. Emulator: run gradle :app:connectedDebugAndroidTest with an authorized emulator. Verify portrait/landscape, 320dp width, 200% font, keyboard, process restart, picker cancellation, missing viewer, preferences reset, screenshot and recording. Record evidence, do not infer passes from source.
4. Physical phone: ordinary APK only, test original launcher restoration, thermal/battery readings and USB logs. No unlock or flash.
5. Platform: separate AOSP build host, verified source and license inventory, emulator boot, SELinux and update tests. DSU/device-specific support only after compatibility and backup checks; no partition operations without explicit approval.

Not implemented: actual screen-time tracking (settings shortcut only), file copy/move/delete (system picker only), cloud sync, Linux environment, store, game mode, crash-loop recovery, AOSP/GSI/dual boot. Storage policy is tested but not wired to file operations. Focus restore depends on readable boot count and successful preference persistence. No security or crash-free guarantee.
