param([Parameter(ValueFromRemainingArguments=$true)][string[]]$Tasks)
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$version='8.9'
$sha='d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab'
$cache=Join-Path $root '.tools'
$gradle=Join-Path $cache "gradle-$version\bin\gradle.bat"
if (-not (Test-Path $gradle)) {
    New-Item -ItemType Directory -Force $cache | Out-Null
    $zip=Join-Path $cache "gradle-$version-bin.zip"
    if (-not (Test-Path $zip)) {
        Write-Host 'Downloading official Gradle distribution...'
        Invoke-WebRequest -UseBasicParsing "https://services.gradle.org/distributions/gradle-$version-bin.zip" -OutFile $zip
    }
    if ((Get-FileHash $zip -Algorithm SHA256).Hash.ToLowerInvariant() -ne $sha) { throw "Gradle checksum mismatch. Delete $zip and retry." }
    Expand-Archive -Path $zip -DestinationPath $cache -Force
}
Push-Location $root
try { & $gradle @Tasks; if($LASTEXITCODE -ne 0){throw "Gradle failed ($LASTEXITCODE)"} } finally { Pop-Location }
