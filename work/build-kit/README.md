# AALUPAAT OS — build preparation kit
This is a new standalone helper, not the missing Foundation source or a flashable ROM.
1. Use a supported Ubuntu x86_64 build host, approximately 64 GB RAM and at least 400 GB free before source checkout.
2. Follow https://source.android.com/docs/setup/start to install dependencies and download AOSP. Select a pinned supported source revision and record the manifest with `repo manifest -r`.
3. Choose an ARM64 GSI product and lunch target valid for the selected branch using https://source.android.com/docs/core/tests/vts/gsi . No fixed target is assumed because target syntax varies by branch.
4. Run `bash build.sh /absolute/path/to/aosp YOUR_VALIDATED_LUNCH_TARGET`.
5. Recover and integrate the actual AALUPAAT Foundation before branding any output. Rebuild and review changes. This kit does not implement the custom OS features.
6. Verify filesystem integrity with the appropriate filesystem tools and check the checksum. Boot-test a matching virtual target or compatible test device, then verify VINTF, storage, security, touch, networking, display, accessibility, audio, camera, calls and rollback. An ARM64 GSI does not guarantee compatibility with every phone. Do not flash without checking exact model, bootloader, vendor compatibility, partitions and stock recovery image. No automatic flashing is included.
