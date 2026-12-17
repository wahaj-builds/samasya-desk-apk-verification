param([string]$Path)
$b = [IO.File]::ReadAllBytes($Path)
function U16([int]$o) { [BitConverter]::ToUInt16($b, $o) }
function U32([int]$o) { [BitConverter]::ToUInt32($b, $o) }
function I32([int]$o) { [BitConverter]::ToInt32($b, $o) }

$strings = @()
$resMap = @{}
$pos = 8
$depth = 0
while ($pos + 8 -le $b.Length) {
    $type = U16 $pos
    $headerSize = U16 ($pos + 2)
    $chunkSize = U32 ($pos + 4)
    if ($chunkSize -lt 8) { break }
    if ($type -eq 1) {
        $stringCount = U32 ($pos + 8)
        $styleCount = U32 ($pos + 12)
        $flags = U32 ($pos + 16)
        $stringsStart = U32 ($pos + 20)
        $offsetsBase = $pos + $headerSize
        $dataBase = $pos + [int]$stringsStart
        $strings = @()
        for ($i = 0; $i -lt [int]$stringCount; $i++) {
            $so = U32 ($offsetsBase + $i * 4)
            $p = $dataBase + [int]$so
            if (($flags -band 0x100) -ne 0) {
                $n = U16 $p
                $byteLen = U16 ($p + 2)
                $p += 4
                $s = [Text.Encoding]::UTF8.GetString($b, $p, [int]$byteLen)
            } else {
                $n = U16 $p
                $p += 2
                $s = [Text.Encoding]::Unicode.GetString($b, $p, [int]$n * 2)
            }
            $strings += $s
        }
    }
    elseif ($type -eq 0x0180) {
        $count = ($chunkSize - $headerSize) / 4
        for ($i = 0; $i -lt [int]$count; $i++) { $resMap[$i] = ('0x{0:X8}' -f (U32 ($pos + $headerSize + $i*4))) }
    }
    elseif ($type -eq 0x0100) {
        $line = U32 ($pos+8); $prefix = U32 ($pos+16); $uri = U32 ($pos+20)
        $ps = if ($prefix -eq 0xFFFFFFFF) { '' } else { $strings[$prefix] }
        $us = if ($uri -eq 0xFFFFFFFF) { '' } else { $strings[$uri] }
        (' ' * $depth) + "<!-- xmlns:$ps = $us -->"
    }
    elseif ($type -eq 0x0102) {
        $ns = I32 ($pos + 16)
        $nameIdx = I32 ($pos + 20)
        $attrExt = $pos + 16
        $attributeStart = U16 ($attrExt + 8)
        $attributeSize = U16 ($attrExt + 10)
        $attributeCount = U16 ($attrExt + 12)
        $name = if ($nameIdx -ge 0) { $strings[$nameIdx] } else { '?' }
        $nsp = if ($ns -ge 0) { $strings[$ns] } else { '' }
        $attrs = @()
        for ($i = 0; $i -lt $attributeCount; $i++) {
            $a = $attrExt + [int]$attributeStart + $i * [int]$attributeSize
            $ans = I32 $a
            $aname = I32 ($a + 4)
            $raw = I32 ($a + 8)
            $dt = U16 ($a + 15)
            $data = U32 ($a + 16)
            $an = if ($aname -ge 0) { $strings[$aname] } else { '?' }
            if ($raw -ge 0) { $val = $strings[$raw] }
            elseif ($dt -eq 3) { $val = $strings[$data] }
            elseif ($dt -eq 18) { $val = if ($data -ne 0) { 'true' } else { 'false' } }
            elseif ($dt -eq 16) { $val = "$data" }
            elseif ($dt -eq 17) { $val = ('0x{0:X}' -f $data) }
            elseif ($dt -eq 1) { $val = '@0x{0:X8}' -f $data }
            elseif ($dt -eq 0) { $val = 'null' }
            else { $val = ('0x{0:X8}' -f $data) }
            if ($an -eq 'resource' -or $an -eq 'name' -or $an -eq 'package' -or $an -eq 'scheme' -or $an -eq 'host' -or $an -eq 'authorities' -or $an -eq 'targetActivity' -or $an -eq 'value' -or $an -eq 'debuggable' -or $an -eq 'allowBackup' -or $an -eq 'networkSecurityConfig' -or $an -eq 'exported' -or $an -eq 'permission' -or $an -eq 'protectionLevel' -or $an -eq 'launchMode' -or $an -eq 'configChanges' -or $an -eq 'screenOrientation' -or $an -eq 'maxSdkVersion' -or $an -eq 'minSdkVersion' -or $an -eq 'targetSdkVersion' -or $an -eq 'versionCode' -or $an -eq 'versionName' -or $an -eq 'pathPrefix' -or $an -eq 'mimeType' -or $an -eq 'action' -or $an -eq 'categories') {
                $attrs += "$an=$val"
            }
        }
        $rid = if ($resMap.ContainsKey($nameIdx)) { ' [' + $resMap[$nameIdx] + ']' } else { '' }
        (' ' * $depth) + "<$name$rid " + ($attrs -join ' ') + '>'
        $depth++
    }
    elseif ($type -eq 0x0103) {
        $depth--
    }
    $pos += [int]$chunkSize
}
