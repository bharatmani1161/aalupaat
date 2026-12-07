#!/usr/bin/env bash
set -eo pipefail
# Explicitly selected source tree and target; no flashing or privileged actions.
if [[ $# != 2 ]]; then echo 'Usage: bash build.sh /absolute/path/to/aosp lunch-target'; exit 2; fi
KIT=$(cd "$(dirname "$0")" && pwd)
TREE=$(realpath "$1")
TARGET=$2
[[ -f "$TREE/build/envsetup.sh" ]] || { echo 'AOSP source tree missing'; exit 1; }
[[ $(uname -m) == x86_64 ]] || { echo 'Expected x86_64 Linux host'; exit 1; }
FREE=$(df -Pk "$TREE" | awk 'NR==2 {print $4}')
(( FREE >= 150*1024*1024 )) || { echo 'Need at least 150 GiB free for build output (source already present)'; exit 1; }
RAM=$(awk '/MemTotal/ {print $2}' /proc/meminfo)
(( RAM >= 60*1024*1024 )) || { echo 'Use a host with approximately 64 GB RAM'; exit 1; }
cd "$TREE"
source build/envsetup.sh
lunch "$TARGET"
[[ $(get_build_var TARGET_ARCH) == arm64 ]] || { echo 'Not an ARM64 target'; exit 1; }
PRODUCT_OUT=$(get_abs_build_var PRODUCT_OUT)
m -j"${JOBS:-$(nproc)}" systemimage
[[ -s "$PRODUCT_OUT/system.img" ]] || { echo 'No system.img produced'; exit 1; }
mkdir -p "$KIT/output"
python3 "$KIT/verify.py" "$PRODUCT_OUT/system.img"
cp "$PRODUCT_OUT/system.img" "$KIT/output/AOSP_ARM64_UNTESTED.img"
(cd "$KIT/output" && sha256sum AOSP_ARM64_UNTESTED.img > SHA256SUMS.txt)
echo 'Build artifact produced. Not boot-tested or AALUPAAT-branded. Do not flash yet.'
