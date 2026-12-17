# Samasya Desk APK — Verification Repository

Static-analysis artifacts for the APK downloaded from
`https://files.catbox.moe/bswutz.apk`.

**App:** Samasya Desk (`com.samasya.desk`), version 1.1 (code 2).
**Original APK SHA-256:** `2E6490553FF15B6469453FE374AEA75FEF3A13B3278A0028EEF205D34474DFE6`.

Full findings and methodology: [`REPORT.md`](REPORT.md).

## Repository layout

GitHub's web uploader did not accept the original nested folder structure or the
5.2 MB APK, so every artifact is stored at the repository root with its relative
path encoded using `__` in place of `/`. For example:

| Repository filename | Original bundle path |
|---|---|
| `apk__bswutz.apk.part1` / `apk__bswutz.apk.part2` | `apk/bswutz.apk.part1` / `apk/bswutz.apk.part2` |
| `AndroidManifest.binary.xml` | `manifest/AndroidManifest.binary.xml` |
| `AndroidManifest.decoded.xml` | `manifest/AndroidManifest.decoded.xml` |
| `manifest_dump.txt` | `manifest/manifest_dump.txt` |
| `signing__cert_1.der` | `signing/cert_1.der` |
| `signing__certificate.txt` | `signing/certificate.txt` |
| `scripts__verify.ps1` | `scripts/verify.ps1` |
| `decompiled__com__samasya__desk__MainActivity.java` | `decompiled/com/samasya/desk/MainActivity.java` |
| `web_assets__public__assets__index-DWymBweU.js` | `web_assets/public/assets/index-DWymBweU.js` |

The complete mapping is in [`file_map.txt`](file_map.txt).

## Verify the APK

The original APK exceeds GitHub's web-upload limit, so it is split into two parts.
Reassemble and check the hash on Windows PowerShell:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\reassemble_apk_flat.ps1
```

Expected result: `Integrity: OK` with SHA-256
`2E6490553FF15B6469453FE374AEA75FEF3A13B3278A0028EEF205D34474DFE6`.

Then check individual extracted artifacts:

```powershell
Get-FileHash .\AndroidManifest.binary.xml -Algorithm SHA256
Get-FileHash .\signing__cert_1.der -Algorithm SHA256
Get-FileHash .\web_assets__public__assets__index-DWymBweU.js -Algorithm SHA256
keytool -printcert -file .\signing__cert_1.der
```

The `scripts__*.ps1` files are the original tools used during analysis; they expect
the nested bundle layout. Rename `__` to `/` in their paths if you restore that
layout locally.

## Reproduce decompilation

After reassembling `bswutz.apk` (Java 17+ required):

```powershell
jadx -d out --show-bad-code .\bswutz.apk
```

## Scope / limitations

Analysis was **static only**. The APK was not installed or executed, and no
dynamic or network monitoring was performed. No malware or exfiltration
indicators were found. The app contains hardcoded demo credentials stored in
`localStorage` with plaintext comparison; see `REPORT.md`.
