#!/usr/bin/env bash
set -euo pipefail
if (( $# != 4 )); then
    echo "Usage: $0 AOSP_ROOT VERIFIED_APK BASE_PRODUCT_MK LUNCH_RELEASE" >&2
    exit 2
fi
root=$(realpath "$1")
apk=$(realpath "$2")
base=$3
release=$4
[[ -f "$root/build/envsetup.sh" && -f "$apk" ]]
[[ "$base" =~ ^[a-zA-Z0-9_/-]+\.mk$ && -f "$root/$base" ]]
[[ "$release" =~ ^[a-zA-Z0-9_]+$ ]]
tool=${APKSIGNER:-apksigner}
"$tool" verify --min-sdk-version 29 "$apk"
here=$(cd "$(dirname "$0")" && pwd)
dest="$root/vendor/aalupaat"
mkdir -p "$root/vendor"
mkdir "$dest" || { echo "Existing product directory: $dest" >&2; exit 1; }
cp "$here/aalu/"{Android.bp,product.mk} "$dest/"
cp "$apk" "$dest/AaluHome.apk"
cat > "$dest/AndroidProducts.mk" <<MAKE
PRODUCT_MAKEFILES := \$(LOCAL_DIR)/aalupaat_cf_x86_64.mk
COMMON_LUNCH_CHOICES := aalupaat_cf_x86_64-${release}-userdebug
MAKE
cat > "$dest/aalupaat_cf_x86_64.mk" <<MAKE
\$(call inherit-product, $base)
\$(call inherit-product, vendor/aalupaat/product.mk)
PRODUCT_NAME := aalupaat_cf_x86_64
PRODUCT_BRAND := AALUPAAT
PRODUCT_MODEL := AALUPAAT Virtual Phone
MAKE
echo "Run from AOSP root after sourcing build/envsetup.sh:"
echo "lunch aalupaat_cf_x86_64-${release}-userdebug"
echo "m AaluHome"
echo "m"
