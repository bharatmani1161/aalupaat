# 2026-12-07 — Linux Desktop 0.11 candidate

- Previous 0.9 Preview and 0.10 Desktop cloud workflows completed successfully (runs 47772153172 and 47775481736). 0.10 retains HOME registration and uses separate debug package `.desktop`.
- Approved 0.11 Linux Desktop changes are tracked in `.github/workflows/aalupaat-mobile-build.yml`, commit `7719f7137aedc6a1b89c6f7d922204c2de91f21a`. The workflow applies guarded transformations to the pinned source import, checks localized resources, compiles/lints, verifies the APK and exports source diff/build evidence. Six palette presets, three separate pinned-app workspaces, optional monospace clock, dock position, compact grid, app labels, optional battery/free space strip and actual Android settings shortcuts are implemented as build-time source changes. No new dependencies or permissions. Separate package `.linux` preserves older installations; default Home selection is user-controlled.
- 0.11 run 47776058894 was in progress at this update; no physical device or emulator tests, performance measurements, full OS image, or system control replacement verified. Termux is optional and must be installed separately. Theme covers launcher screens only.

---

# Foundation engineering pass

## Multi-device ARM64 GSI preparation

Launcher settings now fall back to Default Apps when a vendor lacks the
dedicated Home chooser, and to wireless or general settings when the Internet
panel is unavailable. Rebuilt launcher APK v2 signature verified. Current
launcher SHA-256:
`3537ccad595b597fa8355dbe4571d640af05ad6242079d2e9832215b152948e0`.
Device behavior still needs functional testing. Added cloud runner preflight
commands to the ARM64 GSI runbook.

Inspected the kit's six files and staged it under `work/build-kit`. ZIP CRC
verification passed. SHA-256:
`ac4b84626b094db152ad3e945312911fc0346a6476fc0598cf7195b13f84a8a2`.
Seven kit verifier unit tests passed. The new build script passed Bash syntax
checking and rejected the Windows host as expected. Compilation and image
boot testing remain open. The host has no configured Android AVD, no installed
WSL distribution, 15.7 GiB RAM, and less than 160 GiB free on D:.
ADB still identified the attached phone as Redmi 9i dandelion.
The offline Foundation Gradle run completed successfully in 37 seconds. Lint
ran again. Core test and both APK assembly tasks were up to date, so this
run did not execute fresh unit tests or device instrumentation.

Moved the Redmi 9i fastboot rollback archive to
`D:/AALUPAAT-stock-fastboot.tgz` and verified SHA-256 before removing the
workspace copy. This recovered approximately 2.8 GB on C:.
The supplied v0.5 archive was extracted. Baseline build and smoke commands initially stopped before compilation because Gradle and kotlinc were absent. Tool provisioning subsequently succeeded. Keep prior v0.5 reports as historical evidence.

JDK 17, Gradle 8.9, Android SDK/Build Tools 35 and platform tools were installed in writable task storage. The original 599 assertions and 4 JUnit tests were reproduced. Updated host result is 599 assertions, 11 JUnit methods and 4 bridge integration tests. App and emulator verification are tracked in TEST_REPORT.md. AOSP source requires a larger builder.

Added exclusive-publication race regression. Updated host verification: 11 JUnit tests passed. Queried OSV for the resolved debug runtime classpath (82 coordinates, zero matches). Wider tooling cache scan returned advisory matches; see SECURITY_REPORT.md.

Both original and updated debug APKs were compiled. The updated APK passed apksigner v2 verification. The Android instrumentation APK compiled. See TEST_REPORT.md for the emulator result.

## Redmi 9i device-image preflight · 2026-12-07

The user clarified that MIUI must remain installed and that the intended OS
switch is at power-on. Current device evidence leaves this blocked. No tested
boot selector for M2006C3LII was found, and the device has no A/B slots or DSU.
The launcher-on-MIUI fallback uses Android's Home selection after boot.

Follow-up: downloaded Xiaomi's recovery ZIP to `work/stock-recovery.zip`.
Its 1,812,063,612-byte size and MD5 `0179984aa5ed3b7a1fe47213016bdbfc`
matched the published values. OTA metadata matches the connected phone's
fingerprint and identifies `dandelion` as the target. SHA-256 is
`1ef2da23f10e842e8d08088a43efe76292bcbf4f99acd4db2ac7685d92cd0e9f`.
OTA signature verification remains open. The matching fastboot rollback
archive was originally staged at `work/stock-fastboot.tgz`. Its 2,798,611,928-byte download
matched published MD5 `95033c23b41c543929ae79731224a380`. SHA-256 is
`695f10a3a666d621132788b91438012138708510fe5207e23ef950a72ef3ce98`.
`platform/dandelion/Verify-StockPackages.ps1` passed on both archives.
Read the full fastboot archive listing successfully and confirmed it includes
`super.img`, `boot.img`, `recovery.img`, and all three stock vbmeta images.
No runnable shell for a suitably sized remote Linux host is attached to this
workspace. The visible Cloud configuration has no repository attached.
An unrestricted WSL check confirmed there are no installed distributions.
Added the Android 10 launcher prebuilt Make module with a byte-preserving
copy rule for the v2-signed APK. The system image build remains unrun.
Corrected the Linux build commands to use the pinned Android 10 `aosp_arm`
product after reviewing upstream Binder definitions.

Restored the supplied source and platform-input archives into this workspace.
Exactly one authorized USB device identified as M2006C3LII / `dandelion`,
Android 10, V12.0.26.0.QCDINXM. No serial number or IMEI is recorded.

Read-only inspection verified a 32-bit ARM Android userspace on a 64-bit ARM
4.9.190 kernel with 64-bit Binder, Treble, VINTF target level 4, VNDK 29,
dynamic `super`, non-A/B layout, file-based encryption, locked bootloader and
green AVB. DSU is absent. The viable generic image class is `arm32_binder64`;
this is not evidence that an available image boots or that hardware works.

Added the repeatable device preflight and documented device constraints under
`platform/dandelion/`. Captured VINTF files are under `work/device-preflight/`.
Verified the exact stock recovery filename on Xiaomi's CDN (HTTP 200,
1,812,063,612 bytes) and recorded its published MD5. It has not been downloaded,
so local full-file hash verification remains open. No unlock, wipe, reboot,
flash, or partition change was performed.

This PC has 15.7 GiB RAM, 12 logical CPUs, and 161.4 GiB free on its largest
drive. Docker's Linux engine is not running and WSL was inaccessible. It does
not meet the 64 GiB RAM / 400 GiB free Linux AOSP-builder requirement.

Local Gradle 8.9 verification completed successfully in 4m29s: 11 core JUnit
methods passed, `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, and
`:app:lintDebug` passed. Lint produced zero errors and eight warnings (the seven
previous dependency-version notices plus the expected API-35 target-age warning
on this later SDK). The debug APK is 22,720,335 bytes with SHA-256
`82c600f9e1941e3f79b8e385b54d1728f8b73599360ab6e7cf99a8ec4c4447a6` and
passes APK Signature Scheme v2 verification. The Android-test APK is 2,278,603
bytes with SHA-256
`ab3a6f9eec03faf22150d6b132d8572a62d871232cd6964e16c5c64e428a2b78`.
