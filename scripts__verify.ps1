param([string]$Bundle = (Split-Path -Parent $PSScriptRoot))
Add-Type -AssemblyName System.IO.Compression.FileSystem

$apk = Join-Path $Bundle 'apk\bswutz.apk'
if (-not (Test-Path $apk)) { throw "APK not found: $apk" }

"== APK =="
Get-Item $apk | Select-Object FullName, Length, LastWriteTime | Format-List

"== SHA-256 =="
$expected = @{
    'apk\bswutz.apk'                              = '2E6490553FF15B6469453FE374AEA75FEF3A13B3278A0028EEF205D34474DFE6'
    'manifest\AndroidManifest.binary.xml'         = ''
    'signing\cert_1.der'                          = ''
    'web_assets\public\assets\index-DWymBweU.js'  = ''
}
foreach ($rel in $expected.Keys) {
    $p = Join-Path $Bundle $rel
    if (Test-Path $p) {
        $h = (Get-FileHash $p -Algorithm SHA256).Hash
        $status = if ($expected[$rel] -and $h -ne $expected[$rel]) { 'MISMATCH' } else { 'OK' }
        "{0}  {1}  {2}" -f $h, $status, $rel
    }
}

"== ZIP entries =="
$z = [System.IO.Compression.ZipFile]::OpenRead($apk)
$z.Entries | Select-Object FullName, Length | Format-Table -AutoSize
$z.Dispose()
