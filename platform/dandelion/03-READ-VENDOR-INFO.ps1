$ErrorActionPreference = 'Stop'

$adbCommand = Get-Command adb.exe -ErrorAction SilentlyContinue
if ($adbCommand) {
    $adb = $adbCommand.Source
} else {
    $sdkAdb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
    if (-not (Test-Path -LiteralPath $sdkAdb)) { throw 'adb.exe was not found on PATH or in the default Android SDK.' }
    $adb = $sdkAdb
}

$deviceRows = @(& $adb devices | Select-Object -Skip 1 | Where-Object { $_ -match '\S' })
$authorizedRows = @($deviceRows | Where-Object { $_ -match '\tdevice$' })
if ($deviceRows.Count -ne 1 -or $authorizedRows.Count -ne 1) {
    throw "Expected exactly one connected, authorized ADB device; found $($deviceRows.Count) entries and $($authorizedRows.Count) authorized."
}

# Use the transport identifier only as an ADB selector; never print it.
$deviceId = ($authorizedRows[0] -split '\s+')[0]
function Get-Property([string]$Name) {
    $value = & $adb -s $deviceId shell getprop $Name
    "{0}={1}" -f $Name, $value.Trim()
}

'# Identity (no serial or IMEI)'
@('ro.product.model', 'ro.product.device', 'ro.product.vendor.device', 'ro.build.version.release', 'ro.build.version.sdk', 'ro.build.version.incremental', 'ro.miui.ui.version.name') | ForEach-Object { Get-Property $_ }

'# ABI and kernel'
@('ro.product.cpu.abilist', 'ro.product.cpu.abilist32', 'ro.product.cpu.abilist64') | ForEach-Object { Get-Property $_ }
& $adb -s $deviceId shell uname -a

'# Treble, AVB, encryption and update layout'
@('ro.treble.enabled', 'ro.boot.dynamic_partitions', 'ro.boot.slot_suffix', 'ro.boot.verifiedbootstate', 'ro.boot.vbmeta.device_state', 'ro.crypto.type', 'ro.crypto.state', 'ro.build.ab_update', 'ro.virtual_ab.enabled', 'ro.vndk.version', 'ro.product.first_api_level') | ForEach-Object { Get-Property $_ }

'# Binder devices and kernel ABI settings'
& $adb -s $deviceId shell ls -l /dev/binder /dev/hwbinder /dev/vndbinder
& $adb -s $deviceId shell zcat /proc/config.gz | Select-String 'CONFIG_64BIT|CONFIG_ARM64=y|CONFIG_ANDROID_BINDER_IPC_32BIT|CONFIG_ANDROID_BINDER_DEVICES'

'# VINTF, dynamic-system feature, partitions and capacity'
& $adb -s $deviceId exec-out cat /vendor/etc/vintf/manifest.xml |
    Select-String '<manifest|target-level' | Select-Object -First 2
& $adb -s $deviceId shell pm has-feature android.software.dynamic_system
& $adb -s $deviceId shell ls -l /dev/block/by-name
& $adb -s $deviceId shell df -h / /system /vendor /product /data
