$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$sdk=if($env:ANDROID_HOME){$env:ANDROID_HOME}elseif($env:ANDROID_SDK_ROOT){$env:ANDROID_SDK_ROOT}else{Join-Path $env:LOCALAPPDATA 'Android\Sdk'}
$java=if($env:JAVA_HOME){Join-Path $env:JAVA_HOME 'bin\java.exe'}else{(Get-Command java -ErrorAction SilentlyContinue).Source}
Write-Host "SDK: $sdk"
if(-not $java -or -not (Test-Path $java)){throw 'Install JDK 17 and set JAVA_HOME.'}
& $java -version
if(-not (Test-Path (Join-Path $sdk 'platforms\android-35\android.jar'))){throw 'Install Android SDK Platform 35.'}
if(-not (Test-Path (Join-Path $sdk 'build-tools\35.0.0'))){throw 'Install Android SDK Build Tools 35.0.0.'}
$env:ANDROID_HOME=$sdk
$env:ANDROID_SDK_ROOT=$sdk
Write-Host 'SDK files present. Gradle build is the definitive toolchain check.'
