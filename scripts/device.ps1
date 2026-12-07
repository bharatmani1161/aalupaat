param([ValidateSet('Info','Install','Logs','Screenshot','Crash','Uninstall')][string]$Action='Info',[string]$Apk)
$ErrorActionPreference='Stop'
$sdk=if($env:ANDROID_HOME){$env:ANDROID_HOME}elseif($env:ANDROID_SDK_ROOT){$env:ANDROID_SDK_ROOT}else{Join-Path $env:LOCALAPPDATA 'Android\Sdk'}
$adb=Join-Path $sdk 'platform-tools\adb.exe'
if(-not (Test-Path $adb)){ $cmd=Get-Command adb -ErrorAction SilentlyContinue; if(-not $cmd){throw 'Download Android SDK Platform Tools from developer.android.com/tools/releases/platform-tools, extract them and add the platform-tools directory to PATH.'}; $adb=$cmd.Source }
$lines=@(& $adb devices); if($LASTEXITCODE -ne 0){throw 'ADB connection failed.'}

$devices=@($lines | Where-Object {$_ -match '^\S+\s+device\s*$'})
if($devices.Count -ne 1){throw 'Connect exactly one authorized device. Approve USB debugging on the phone.'}
$serial=($devices[0] -split '\s+')[0]
function Run-Adb { & $adb -s $serial @args; if($LASTEXITCODE -ne 0){throw 'ADB command failed.'} }
$stamp=Get-Date -Format 'yyyyMMdd-HHmmss-fff'
switch($Action){
 'Screenshot' {
   $path=Join-Path (Get-Location) "aalupaat-$stamp.png"
   $process=New-Object System.Diagnostics.Process
   $process.StartInfo.FileName=$adb
   if($serial -notmatch '^[a-zA-Z0-9._:-]+$'){throw 'Unsupported ADB serial format.'}
   $process.StartInfo.Arguments="-s $serial exec-out screencap -p"
   $process.StartInfo.UseShellExecute=$false
   $process.StartInfo.RedirectStandardOutput=$true
   $file=[IO.File]::Open($path,[IO.FileMode]::CreateNew)
   $ok=$false
   try {
     $null=$process.Start()
     $process.StandardOutput.BaseStream.CopyTo($file)
     $process.WaitForExit()
     if($process.ExitCode -ne 0 -or $file.Length -lt 8){throw 'Screenshot capture failed.'}
     $ok=$true
   } finally { $file.Dispose(); $process.Dispose(); if(-not $ok){Remove-Item -LiteralPath $path} }
   Write-Host "Saved $path"
 }
 'Crash' {
   Write-Host 'Crash buffer can include other applications and personal information. Keep the export private.'
   if((Read-Host 'Type EXPORT to save locally') -cne 'EXPORT'){break}
   Run-Adb logcat -b crash -d | Out-File -Encoding utf8 "crashes-$stamp.txt"
 }
 'Uninstall' {
   Write-Host 'Select your previous default Home in Android Settings first. Removing AALUPAAT also deletes its local settings.'
   if((Read-Host 'Type REMOVE to uninstall org.aalupaat.home') -ceq 'REMOVE'){Run-Adb uninstall org.aalupaat.home}
 }
 'Info' { foreach($prop in @('ro.product.model','ro.product.device','ro.product.cpu.abilist','ro.build.version.sdk','ro.build.version.release','ro.boot.dynamic_partitions','ro.boot.slot_suffix','ro.build.version.security_patch','ro.treble.enabled','ro.boot.verifiedbootstate')) { Write-Host "${prop}:"; Run-Adb shell getprop $prop }; Run-Adb shell dumpsys battery
   Run-Adb shell df -h /data
   Write-Host 'DSU feature advertised by Android:'
   Run-Adb shell pm has-feature android.software.dynamic_system
   Write-Host 'An advertised feature does not establish image signature, vendor or storage compatibility.' }
 'Install' {
   if(-not $Apk){$Apk=Read-Host 'Enter full path to the built APK'}
   $Apk=$Apk.Trim('"'); if(-not (Test-Path -LiteralPath $Apk -PathType Leaf)){throw 'APK not found.'}
   if([IO.Path]::GetExtension($Apk) -ne '.apk'){throw 'Only APK files are accepted.'}
   Get-FileHash -LiteralPath $Apk -Algorithm SHA256 | Format-List
   if((Read-Host 'Type INSTALL to approve ordinary APK installation') -cne 'INSTALL'){Write-Host 'Cancelled.';break}
   Run-Adb install -r $Apk
 }
 'Logs' { Write-Host 'Local debug logs may contain sensitive data. Review before sharing.'; Run-Adb logcat -d -s AALUPAAT AndroidRuntime }
}
