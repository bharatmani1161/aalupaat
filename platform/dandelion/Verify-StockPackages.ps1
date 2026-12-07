param(
    [string]$Recovery = 'work/stock-recovery.zip',
    [string]$Fastboot = 'D:/AALUPAAT-stock-fastboot.tgz'
)

$ErrorActionPreference = 'Stop'

$packages = @(
    @{ Path = $Recovery; Md5 = '0179984aa5ed3b7a1fe47213016bdbfc' }
    @{ Path = $Fastboot; Md5 = '95033c23b41c543929ae79731224a380' }
)

foreach ($package in $packages) {
    $file = Get-Item -LiteralPath $package.Path
    $md5 = (Get-FileHash -LiteralPath $file.FullName -Algorithm MD5).Hash
    if ($md5 -ne $package.Md5) {
        throw "Published MD5 mismatch for $($package.Path): $md5"
    }
    [pscustomobject]@{
        Path = $package.Path
        Bytes = $file.Length
        MD5 = $md5
        SHA256 = (Get-FileHash -LiteralPath $file.FullName -Algorithm SHA256).Hash
    }
}
