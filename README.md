# Samasya Desk APK — Verification Bundle

This bundle contains the artifacts used for the static analysis of the APK
downloaded from `https://files.catbox.moe/bswutz.apk`.

## Contents

| Path | Description |
|---|---|
| `apk/bswutz.apk` | Original APK (bit-identical to the download) |
| `hashes.txt` | SHA-256 hashes of the APK and key extracted files |
| `file_list.txt` | Full ZIP entry listing of the APK |
| `manifest/AndroidManifest.decoded.xml` | Human-readable manifest (decoded with jadx 1.5.7) |
| `manifest/AndroidManifest.binary.xml` | Raw binary `AndroidManifest.xml` from the APK |
| `manifest/manifest_dump.txt` | Output of `scripts/parse_axml.ps1` |
| `signing/cert_1.der` | Signing certificate extracted from the APK Signature Block (v2) |
| `signing/certificate.txt` | `keytool -printcert` output |
| `scripts/parse_axml.ps1` | Standalone binary-AXML parser used for verification |
| `scripts/parse_signing.ps1` | Standalone APK Signature Block parser |
| `scripts/verify.ps1` | Recomputes all hashes and prints the ZIP listing |
| `web_assets/` | All `assets/` files extracted from the APK, including the React bundle `assets/public/assets/index-DWymBweU.js` |
| `decompiled/com/` | jadx-decompiled application/Capacitor classes (`com.samasya`, `com.getcapacitor`) |

## Quick verification

On Windows PowerShell:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\verify.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\parse_axml.ps1 -Path .\manifest\AndroidManifest.binary.xml
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\parse_signing.ps1 -Apk .\apk\bswutz.apk
keytool -printcert -file .\signing\cert_1.der
```

Expected APK SHA-256:

```
2E6490553FF15B6469453FE374AEA75FEF3A13B3278A0028EEF205D34474DFE6
```

To reproduce the full decompilation (requires Java 17+):

```
jadx -d out --show-bad-code apk/bswutz.apk
```

## Scope / limitations

Analysis was **static only**. The APK was not installed or executed on a device.
No dynamic/network monitoring was performed. Findings and methodology are in
`REPORT.md`.
