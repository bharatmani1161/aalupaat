# Next milestone — Linux Desktop 0.11

1. Inspect [run 47776058894](https://github.com/bharatmani1161/aalupaat/actions/runs/47776058894). Require all build/lint/signature and HOME registration steps to pass before delivery. Use `AALUPAAT-Linux-APK` and `AALUPAAT-Linux-Build-Evidence`; record the APK checksum separately from the ZIP checksum.
2. On Redmi 9i, install alongside MIUI and previous AALUPAAT packages. Open normally first; select default Home only when the user explicitly chooses to. Check all six themes, English/Nepali, workspace pin isolation across app restart, search, dock positions, file picker, app launching, Back/Recents, real notifications, volume keys and reboot. Record screenshots, memory and startup timings. Restore MIUI Home using Android default apps if desired. No OS flashing/unlock.
3. Persist generated source into a dedicated reviewed source branch (currently build-time patch pipeline). Plan stable user-owned signing before an in-place debug-package upgrade; CI ephemeral debug signatures may differ.

---

# Resume development

## Current multi-device ARM64 track

The first physical target is now Redmi Note 9. Use
`platform/arm64-gsi/README.md` for the pinned external build, staging and
validation commands. The connected USB device is still the Redmi 9i
`dandelion`, so the Note 9 variant and its stock packages remain unverified.
No ARM64 system image has been built or booted.

## Updated priority: retain MIUI

The requested hardware outcome is an MIUI/AALUPAAT boot selector on the
Redmi 9i M2006C3LII. A single-system replacement does not satisfy this
requirement. No verified dual-boot implementation is available for this phone
on current evidence. Keep the replacement and GSI build notes below as research.
The existing launcher can run on MIUI and offer a separate Home experience.
It opens a separately installed Termux client for Linux tools. It does not
provide a power-on selector. Confirm this fallback before installing it.

## Current verified state

There is no bootable AALUPAAT OS image. The Redmi 9i preflight on 2026-12-07
identified the plausible GSI class as `arm32_binder64`, with an Android 10 /
VNDK 29 vendor, VINTF target level 4, non-A/B dynamic partitions, locked green
AVB, and no DSU feature. Read `platform/dandelion/README.md` first.

Do not unlock, wipe, flash, resize, or change a partition without explicit user
approval in the active session. Dual boot is not currently supported.

## Next exact Windows commands (read-only)

```powershell
cd C:\Users\Lenovo\Documents\Codex\2026-12-07\continue-my-aalupaat-project-from-this
platform\dandelion\03-READ-VENDOR-INFO.bat

$rom = 'work/stock-recovery.zip'
Get-Item -LiteralPath $rom | Select-Object Length
Get-FileHash -LiteralPath $rom -Algorithm MD5
Get-FileHash -LiteralPath $rom -Algorithm SHA256
```

Expected recovery size is `1812063612` bytes and expected MD5 is
`0179984aa5ed3b7a1fe47213016bdbfc`. The downloaded ZIP matched both
values and its OTA metadata matches the phone. Confirm its SHA-256 against
`PROGRESS.md`. The matching fastboot archive is staged and passed its
published MD5 check. Recheck both with:

```powershell
& ./platform/dandelion/Verify-StockPackages.ps1 | Format-List
```

Verify the recovery OTA signature against trusted stock keys before relying on it.

## Next image-builder commands

Use Linux x86-64 with at least 64 GiB RAM and 400 GiB free disk. First build and
boot an Android 10-compatible ARM32/64-bit-Binder GSI in a virtual or vendor-test
environment; do not target the phone directly.

```sh
repo init -u https://android.googlesource.com/platform/manifest -b android-10.0.0_r41
repo sync -c -j4
repo manifest -r -o resolved-manifest.xml
sha256sum resolved-manifest.xml
source build/envsetup.sh
lunch aosp_arm-userdebug
m -j4 systemimage
```

For the launcher-integrated build, stage the Android 10 Make prebuilt in the
same Linux checkout and add it to the system product before rebuilding:

```sh
FOUNDATION=/path/to/restored/aalupaat
VERIFIED_APK="$FOUNDATION/app/build/outputs/apk/debug/app-debug.apk"
mkdir -p vendor/aalupaat_dandelion
cp "$FOUNDATION/platform/dandelion/Android.mk" vendor/aalupaat_dandelion/
cp "$VERIFIED_APK" vendor/aalupaat_dandelion/AaluHome.apk
printf '\nPRODUCT_PACKAGES += AaluHome\n' >> build/make/target/product/aosp_arm.mk
m -j4 AaluHome systemimage
sha256sum "$ANDROID_PRODUCT_OUT/system.img"
```

Run the product edit once in a dedicated checkout. Verify the installed APK
with `apksigner` and compare its SHA-256 with the input before boot testing.
This integration has yet to be built on Android 10.

The pinned Android 10 product definition identifies `aosp_arm` as the 64-bit
Binder GSI. Its legacy `aosp_arm_ab` sibling explicitly selects 32-bit Binder.
Use this historical tag for engineering bring-up only. Run VINTF/VTS checks
against the captured level-4 vendor manifest, integrate the signed AALUPAAT
launcher, and boot-test SELinux, encryption, launcher fallback, reboot, network,
and core services. A generated `system.img` is not a supported phone release
until all device hardware gates pass.

## Foundation verification

```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
& "$env:USERPROFILE\.gradle\wrapper\dists\gradle-8.9-bin\90cnw93cvbtalezasaz0blq0a\gradle-8.9\bin\gradle.bat" --max-workers=2 :core:test :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

Keep JVM assertions, JUnit, mocked ADB tests, emulator tests, and physical-device
observations separate. Physical launcher flows remain untested in this session.

Last local result on 2026-12-07: Gradle completed all listed tasks successfully
in 4m29s; 11 core JUnit methods passed and lint had zero errors/eight warnings.
The v2-signed launcher APK SHA-256 is
`82c600f9e1941e3f79b8e385b54d1728f8b73599360ab6e7cf99a8ec4c4447a6`.
