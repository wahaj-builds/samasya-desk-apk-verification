param([string]$Apk)
$bytes = [IO.File]::ReadAllBytes($Apk)
# find EOCD
$eocd = -1
for ($i = $bytes.Length - 22; $i -ge [Math]::Max(0, $bytes.Length - 65558); $i--) {
    if ($bytes[$i] -eq 0x50 -and $bytes[$i+1] -eq 0x4b -and $bytes[$i+2] -eq 0x05 -and $bytes[$i+3] -eq 0x06) { $eocd = $i; break }
}
if ($eocd -lt 0) { throw 'EOCD not found' }
$cdOffset = [BitConverter]::ToUInt32($bytes, $eocd + 16)
$trailer = [Text.Encoding]::ASCII.GetString($bytes, $cdOffset - 16, 16)
"CD offset: $cdOffset"
"Trailer magic: $trailer"
if ($trailer -ne 'APK Sig Block 42') { throw 'No APK signing block' }
$blockSize = [BitConverter]::ToUInt64($bytes, $cdOffset - 24)
$blockStart = $cdOffset - [int]$blockSize - 8
"Block size: $blockSize  Start: $blockStart"
$sizeAtStart = [BitConverter]::ToUInt64($bytes, $blockStart)
"Size at start: $sizeAtStart"
$pos = $blockStart + 8
$end = $cdOffset - 24
$certIndex = 0
while ($pos -lt $end) {
    $pairLen = [BitConverter]::ToUInt64($bytes, $pos)
    if ($pairLen -lt 4 -or $pairLen -gt ($end - $pos)) { "Bad pair length at $pos"; break }
    $id = [BitConverter]::ToUInt32($bytes, $pos + 8)
    $valueStart = $pos + 12
    $valueLen = [int]$pairLen - 4
    "Pair id=0x{0:X8} len={1}" -f $id, $valueLen
    if ($id -eq 0x7109871a -or $id -eq 0xf05368c0 -or $id -eq 0x1b93ad61) {
        $p = $valueStart
        $signersLen = [BitConverter]::ToUInt32($bytes, $p); $p += 4
        "  signersLen=$signersLen"
        $signersEnd = $p + [int]$signersLen
        $signerNo = 0
        while ($p -lt $signersEnd) {
            $signerNo++
            $sl = [BitConverter]::ToUInt32($bytes, $p); $p += 4
            $signerStart = $p
            $signedDataLen = [BitConverter]::ToUInt32($bytes, $p); $p += 4
            $sdStart = $p
            $sd = $p
            $digestsLen = [BitConverter]::ToUInt32($bytes, $sd); $sd += 4 + [int]$digestsLen
            $certsLen = [BitConverter]::ToUInt32($bytes, $sd); $sd += 4
            $certsEnd = $sd + [int]$certsLen
            "  signer $signerNo signedDataLen=$signedDataLen certsLen=$certsLen"
            while ($sd -lt $certsEnd) {
                $cl = [BitConverter]::ToUInt32($bytes, $sd); $sd += 4
                if ($cl -le 0 -or $cl -gt ($certsEnd - $sd)) { "  bad cert len $cl"; break }
                $certIndex++
                $certPath = "C:\Users\Syed Wahaj\AppData\Local\Temp\opencode\cert_$certIndex.der"
                [IO.File]::WriteAllBytes($certPath, $bytes[$sd..($sd + [int]$cl - 1)])
                "  cert $certIndex len=$cl saved $certPath"
                $sd += [int]$cl
            }
            $p = $signerStart + [int]$sl
        }
    }
    $pos = $valueStart + [int]$valueLen
}
