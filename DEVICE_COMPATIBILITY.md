# Device compatibility checklist

APK initial target Android 10+ (API 29+) independent of brand and chipset. ARM64 physical devices and x86_64 emulator planned; no device certified. Collect only model/codename, API level, ABI, Treble, verified boot state, free space and battery. Do not publish serials or logs containing personal data.

Before any full OS build for hardware: identify exact board/model/variant, kernel/vendor/HAL and Android branch compatibility, bootloader/AVB constraints, storage layout and encryption, recovery availability, camera/touch/audio/modem/GPS/biometric support, known vulnerabilities and maintenance status. Before installation: verified backup, stock firmware, recovery and rollback test, compatible signed package, explicit user approval, preferably spare test device. DSU availability is device dependent. No flashing scripts included.

The toolkit queries ro.boot.dynamic_partitions, ro.boot.slot_suffix, Treble, verified boot, architecture, Android version, /data capacity and the Android dynamic-system feature. OEM configuration, vendor interfaces and trusted signing keys still determine DSU eligibility. A blank property is unknown. No user-data partition resizing or boot slot switching is performed.
