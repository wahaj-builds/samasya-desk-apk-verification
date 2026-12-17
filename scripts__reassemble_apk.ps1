param([string]$Bundle = (Split-Path -Parent $PSScriptRoot))
$dir = Join-Path $Bundle 'apk'
$p1 = Join-Path $dir 'bswutz.apk.part1'
$p2 = Join-Path $dir 'bswutz.apk.part2'
$out = Join-Path $dir 'bswutz.apk'
if (-not (Test-Path $p1) -or -not (Test-Path $p2)) { throw 'APK parts not found' }
$bytes = [IO.File]::ReadAllBytes($p1) + [IO.File]::ReadAllBytes($p2)
[IO.File]::WriteAllBytes($out, $bytes)
$h = (Get-FileHash $out -Algorithm SHA256).Hash
$expected = '2E6490553FF15B6469453FE374AEA75FEF3A13B3278A0028EEF205D34474DFE6'
"Reassembled: $out"
"SHA-256:     $h"
if ($h -eq $expected) { 'Integrity: OK' } else { "Integrity: MISMATCH (expected $expected)" }
