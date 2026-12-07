# AALUPAAT v0.1 ARM64 GSI engineering build

Use a dedicated Ubuntu Linux x86-64 checkout. Budget 64 GiB RAM and 400 GiB
free before sync. Install the official AOSP host dependencies and Repo, plus
Python 3 and Android SDK Build Tools for `apksigner`.

For a managed cloud runner, check the actual container limits before syncing.
The default environment in this chat was listed without an attached
repository and its current capacity could not be verified.

```sh
uname -sm
df -h .
free -h
cat /sys/fs/cgroup/memory.max /sys/fs/cgroup/cpu.max 2>/dev/null || true
git ls-remote https://android.googlesource.com/platform/manifest refs/tags/android-15.0.0_r36
```

Use the lower of the host memory figure and the cgroup limit. Confirm output
storage is available for multi-gigabyte artifacts before launching the build.

```sh
export FOUNDATION=/absolute/path/to/aalupaat
export KIT=/absolute/path/to/unpacked-build-preparation-kit
export APKSIGNER=/absolute/path/to/android-sdk/build-tools/35.0.0/apksigner
cd "$FOUNDATION"
bash scripts/setup-linux.sh
bash scripts/build-linux.sh
python3 -m unittest discover -s "$KIT" -v
mkdir -p /build/aalupaat-aosp
cd /build/aalupaat-aosp
repo init -u https://android.googlesource.com/platform/manifest -b android-15.0.0_r36
repo sync -c -j8
bash "$FOUNDATION/platform/arm64-gsi/build.sh" "$PWD" \
  "$FOUNDATION/app/build/outputs/apk/debug/app-debug.apk" "$KIT" /build/aalupaat-results
cd /build/aalupaat-results
sha256sum -c SHA256SUMS.txt
```

Android 15 r36 is a pinned engineering baseline. Review security patch
currency before distributing a release. The workflow requires a fresh source
checkout for each attempt. It puts the presigned launcher on the system
partition, checks that the installed APK matches its source, and exports the
resolved AOSP manifest and integration patch. The kit verifier checks image
structure. For filesystem verification, expand sparse images with
`simg2img` and use `e2fsck -fn` on ext4 or `fsck.erofs` on EROFS.

## Boot and functional gates

Boot a matching ARM64 virtual Treble target with compatible kernel and vendor
images. The separate Cuttlefish Foundation build is useful for UI tests.
Only a boot of the ARM64 candidate itself qualifies as an image boot test.
Record `sys.boot_completed`, boot fingerprint, enforcing SELinux, and the
installed launcher with `adb shell pm path org.aalupaat.home`. Run the
Foundation instrumentation suite on a disposable virtual Android target.
Manually verify Home selection and fallback, app launch, APK installation,
file access, settings, display, accessibility, restart, storage and networking.
Record boot and test results alongside the SHA-256. Promote the candidate to
`AALUPAAT_OS_v0.1_ARM64_GSI.img` and regenerate its checksum after required
release gates pass.

## First physical device and recovery

Treat Redmi Note 9 as a model family. Verify the connected model and codename,
ARM64 vendor ABI, kernel, Treble/VINTF and FCM level, partition map and free
logical system space, slot state, encryption and AVB before selecting a
candidate. Redmi 9i `dandelion` has its own notes and stock files.

With only the intended phone authorized, collect the initial read-only
evidence below. Treat a missing value as unknown. Do not publish ADB device IDs.

```sh
adb -d shell getprop ro.product.model
adb -d shell getprop ro.product.device
adb -d shell getprop ro.build.fingerprint
adb -d shell getprop ro.product.cpu.abilist64
adb -d shell getprop ro.treble.enabled
adb -d shell getprop ro.vndk.version
adb -d shell getprop ro.boot.dynamic_partitions
adb -d shell getprop ro.boot.slot_suffix
adb -d shell getprop ro.boot.verifiedbootstate
adb -d shell getprop ro.boot.vbmeta.device_state
adb -d shell getprop ro.crypto.type
adb -d shell uname -rm
adb -d shell ls -l /dev/block/by-name
adb -d shell df -h / /vendor /data
adb -d shell ls /vendor/etc/vintf /odm/etc/vintf
```

For the Note 9, stage and validate the exact regional stock recovery and
fastboot archives. Record checksums and confirm the OEM recovery procedure is
usable before preparing model-specific installation commands.

For an approved physical test, verify the candidate checksum and VINTF, use
the verified device-specific installation mode for its partition layout, and
record the unlock, wipe and flash steps for explicit approval. After boot,
test touch, display, Wi-Fi, mobile data, calls, SMS, audio and microphone,
Bluetooth, cameras, GPS, sensors, encryption and reboot. On a failed boot
return to the verified stock recovery path for that exact model. Leave
relocking out of experimental recovery procedures.

- [AOSP setup](https://source.android.com/docs/setup/start)
- [AOSP GSI guidance](https://source.android.com/docs/core/tests/vts/gsi)
- [Pinned GSI product directory](https://android.googlesource.com/device/generic/common/+/refs/tags/android-15.0.0_r36/)
