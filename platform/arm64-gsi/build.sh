#!/usr/bin/env bash
set -eo pipefail

if [[ $# != 4 ]]; then
    echo "Usage: bash $0 AOSP_ROOT VERIFIED_APK KIT_DIRECTORY NEW_OUTPUT_DIRECTORY" >&2
    exit 2
fi
[[ $(uname -s) == Linux && $(uname -m) == x86_64 ]] || {
    echo 'A Linux x86-64 builder is required' >&2
    exit 1
}
tree=$(realpath "$1")
apk=$(realpath "$2")
kit=$(realpath "$3")
output=$(realpath -m "$4")
[[ -f "$tree/build/envsetup.sh" && -f "$tree/device/generic/common/gsi_arm64.mk" && -f "$kit/verify.py" ]]
[[ ! -e "$output" ]]
available=$(df -Pk "$tree" | awk 'END {print $4}')
(( available >= 150*1024*1024 )) || { echo 'Need 150 GiB free after source sync' >&2; exit 1; }
"${APKSIGNER:-apksigner}" verify --min-sdk-version 29 "$apk"

cd "$tree"
product=device/generic/common/gsi_arm64.mk
git -C device/generic/common diff --quiet HEAD -- gsi_arm64.mk
dest=vendor/aalupaat_gsi
mkdir -p vendor
mkdir "$dest"
cp "$apk" "$dest/AaluHome.apk"
cat > "$dest/Android.bp" <<'BP'
android_app_import {
    name: "AaluGsiHome",
    apk: "AaluHome.apk",
    presigned: true,
    preprocessed: true,
    dex_preopt: { enabled: false },
}
BP
cat >> "$product" <<'MAKE'

PRODUCT_PACKAGES += AaluGsiHome
PRODUCT_ARTIFACT_PATH_REQUIREMENT_ALLOWED_LIST += system/app/AaluGsiHome/%
MAKE

source build/envsetup.sh
lunch gsi_arm64-aosp_current-userdebug
[[ $(get_build_var TARGET_ARCH) == arm64 ]]
m -j"${JOBS:-8}" AaluGsiHome systemimage
product_out=$(get_abs_build_var PRODUCT_OUT)
installed="$product_out/system/app/AaluGsiHome/AaluGsiHome.apk"
cmp "$apk" "$installed"
python3 "$kit/verify.py" "$product_out/system.img"
repo manifest -r -o "$tree/aalupaat-resolved-manifest.xml"
mkdir -p "$output"
cp --sparse=always "$product_out/system.img" "$output/AALUPAAT_OS_v0.1_ARM64_GSI.UNTESTED.img"
cp "$tree/aalupaat-resolved-manifest.xml" "$output/"
cp "$dest/Android.bp" "$output/AaluGsiHome.Android.bp"
git -C device/generic/common diff -- gsi_arm64.mk > "$output/aosp-product.patch"
(cd "$output" && sha256sum AALUPAAT_OS_v0.1_ARM64_GSI.UNTESTED.img aalupaat-resolved-manifest.xml AaluGsiHome.Android.bp aosp-product.patch > SHA256SUMS.txt)
