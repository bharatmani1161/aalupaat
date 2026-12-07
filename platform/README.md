# Virtual Android integration
The supplied Soong import installs a presigned APK as an ordinary product app. It needs no platform certificate, privileged allowlist, custom service, HAL or SELinux exception. Keep the stock launcher installed for recovery. The default Home role remains under Android control.

Use a separate Linux x86-64 builder with at least 400 GB free disk and 64 GB RAM for current AOSP releases. On this much smaller host only the integration inputs can be prepared. Obtain repo from the official Android source instructions and select an approved, currently maintained release tag. Record the resolved manifest before building. The example below targets Android 15 build conventions. Confirm the available product/release combination in the selected checkout.

```sh
repo init -u https://android.googlesource.com/platform/manifest -b "$REVIEWED_AOSP_TAG"
repo sync -c -j4
repo manifest -r -o resolved-manifest.xml
mkdir -p vendor/aalupaat
cp "$FOUNDATION"/platform/aalu/{Android.bp,product.mk} vendor/aalupaat/
cp "$SIGNED_VERIFIED_APK" vendor/aalupaat/AaluHome.apk
source build/envsetup.sh
```

In a derived Cuttlefish x86_64 phone product makefile, inherit its upstream phone product, then add `$(call inherit-product, vendor/aalupaat/product.mk)`. Register that product in AndroidProducts.mk and select its lunch combination using the upstream release configuration. Run `m AaluHome` followed by `m`. Boot the matching host package and images using launch_cvd on a KVM host. Verify boot completion, Home selection and fallback, enforcing SELinux, file-based encryption, application install, network and restart. Record build fingerprint, image hashes and logs. Production keys, signed OTA, AVB rollback indexing and vendor security support need separate release engineering and testing. The integration recipe has not been built.

Evaluate GSI/VINTF compatibility and OEM DSU trust only after the virtual target passes. DSU needs sufficient real userdata space and OEM support for the image signature. Its separate data image has a configured capacity. Free-space checks cannot establish boot compatibility or guarantee growth. No partition writer is included.
