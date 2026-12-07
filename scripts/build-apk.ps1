$ErrorActionPreference='Stop'
. "$PSScriptRoot/preflight.ps1"
& "$PSScriptRoot/gradle.ps1" -Tasks @('--no-daemon',':core:test',':app:testDebugUnitTest',':app:lintDebug',':app:assembleDebug')
$root=Split-Path $PSScriptRoot -Parent
$apk=Join-Path $root 'app\build\outputs\apk\debug\app-debug.apk'
if(-not (Test-Path $apk)){throw 'Build did not produce the expected APK.'}
Write-Host "APK: $apk"
Get-FileHash $apk -Algorithm SHA256
