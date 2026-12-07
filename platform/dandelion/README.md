# Redmi 9i (`dandelion`) image preflight

Target verified over authorized, read-only ADB on 2026-12-07: Xiaomi Redmi 9i
M2006C3LII, India firmware V12.0.26.0.QCDINXM, Android 10. No serial number or
IMEI is recorded.

## Observed image constraints

- Android userspace exposes only `armeabi-v7a,armeabi` while the kernel is ARM64 (`CONFIG_ARM64=y`, `CONFIG_64BIT=y`, `uname -m` reports `armv8l`).
- Binder is 64-bit: its three devices exist and `CONFIG_ANDROID_BINDER_IPC_32BIT` is disabled. The plausible generic image class is **ARM32 userspace with 64-bit Binder** (`arm32_binder64`). ARM64 and 32-bit-Binder ARM GSIs are incompatible.
- Treble is enabled. The vendor manifest declares framework compatibility matrix target level 4; VNDK is 29 and the device launched on API 29.
- The phone is non-A/B but uses a dynamic `super` partition with logical system/vendor/product mounts. Separate physical `boot`, `recovery`, `dtbo`, and AVB metadata partitions exist.
- AVB is green, the bootloader is locked, file-based encryption is active, and the dynamic-system feature is absent.

These facts identify an image class, not a bootable or installable image. Camera,
audio, radio/IMS, Wi-Fi, Bluetooth, sensors, GPS, encryption, SELinux, and
recovery compatibility remain unverified. A candidate must pass virtual boot
and VINTF checks before any phone installation is planned.

## Stock restoration prerequisite

Official-server recovery URL:

`https://cdnorg.d.miui.com/V12.0.26.0.QCDINXM/miui_DANDELIONINGlobal_V12.0.26.0.QCDINXM_0179984aa5_10.0.zip`

- Expected size: 1,812,063,612 bytes
- Expected MD5: `0179984aa5ed3b7a1fe47213016bdbfc`
- Server check on 2026-12-07: HTTP 200, `application/zip`, last modified 2023-02-17 02:42:05 GMT

The downloaded copy at `work/stock-recovery.zip` matched the expected size
and MD5. Its OTA metadata matches the running stock fingerprint. The SHA-256
is recorded in `PROGRESS.md`. The matching fastboot rollback package is staged
at `D:/AALUPAAT-stock-fastboot.tgz` and matches the published MD5. Recovery OTA
signature verification remains open.

## Installation paths

The first evaluated path is replacing MIUI with a compatible single-system
image after official bootloader unlock. It requires an unlock, data wipe,
dynamic-partition flashing, and extensive hardware validation. None is
authorized yet.

Dual boot is **not offered**: this exact phone is non-A/B, has no DSU feature,
and no verified device-specific dual-boot implementation is present. Do not
resize userdata, create logical partitions, or switch slots on this evidence.

## Repeat the read-only preflight

```bat
platform\dandelion\03-READ-VENDOR-INFO.bat
```

The script prints no transport serial or IMEI and makes no device changes.
