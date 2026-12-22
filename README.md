<p align="center">
  <img src="docs/icon.png" width="112" alt="Advanced OCR Remote app icon">
</p>

<h1 align="center">Advanced OCR Remote</h1>

<p align="center">
  <b>Make scans searchable on your PC – sent, controlled and fetched from your Android phone</b><br>
  send PDFs, photos and scans · control the recognition · get the results back · Wi-Fi and VPN · 11 languages · no cloud
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84">
  <a href="../../releases/latest"><img alt="Version 1.0" src="https://img.shields.io/badge/Version-1.0-success"></a>
  <img alt="Internet: your own PC only" src="https://img.shields.io/badge/Internet-your%20own%20PC%20only-lightgrey">
</p>

<p align="center">
  <b>English</b> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

This app is the remote control for [Advanced OCR](https://github.com/MolNi1993/Advanced-OCR), the text recognition program for Windows. The PC does the work with two OCR engines on its own hardware; the phone sends the documents, shows the progress and gets the searchable PDFs back. There is no cloud and no account: the phone talks to your PC directly.

**Download:** the APK is on the [Releases page](../../releases/latest). Requires Android 8.0 or later and [Advanced OCR 2.0 or later](https://github.com/MolNi1993/Advanced-OCR/releases/latest) on a Windows PC.

## Screenshots

| Pairing by QR code | Recognition in progress | Adding files |
|---|---|---|
| <img src="docs/screenshots/en/01-pair.png" width="270" alt="Pairing by QR code"> | <img src="docs/screenshots/en/02-running.png" width="270" alt="Recognition in progress"> | <img src="docs/screenshots/en/03-add.png" width="270" alt="Adding files"> |

| Finished file | Recognition options | Settings |
|---|---|---|
| <img src="docs/screenshots/en/04-result.png" width="270" alt="Finished file"> | <img src="docs/screenshots/en/05-options.png" width="270" alt="Recognition options"> | <img src="docs/screenshots/en/06-settings.png" width="270" alt="Settings"> |

## Features

- **Send:** share PDFs and images from any other app, pick files or photos, or scan paper with the camera (several pages as one PDF)
- **Control:** start, pause and cancel; progress with page, step and remaining time, also as a notification
- **Queue on the go:** files sent while the PC is busy are processed right afterwards; if the PC is off, the app waits and sends later
- **Recognition:** choose quality mode, document languages, text file and quality report without walking to the PC
- **Results:** finished PDFs are saved to `Downloads/Advanced OCR` automatically, even in the background; open, share or fetch older results from the PC
- **11 languages:** English, German, Mandarin Chinese, Hindi, Spanish, French, Arabic, Bengali, Portuguese, Russian and Urdu, chosen on first start; light and dark theme

## Connecting

| Route | When | Requirement |
|---|---|---|
| Wi-Fi | phone and PC in the same network | none |
| VPN, e.g. [Tailscale](https://tailscale.com) | on the go, without opening a port in the router | VPN on phone and PC |

1. On the PC in Advanced OCR, open *Settings > Remote access (phone)* and tick *Turn on remote access*.
2. If the Windows firewall blocks access, click *Allow …* in the same window.
3. In the app, tap *Scan QR code*. This is needed only once.

If you want to use Tailscale, connect it on the PC before pairing, so that its address is part of the QR code.

## Privacy and security

- The app contacts only the PC you paired. No advertising, no analytics, no account.
- The connection is encrypted (TLS). The app accepts only the certificate whose fingerprint was in the QR code.
- The code in the QR code is valid for ten minutes and one pairing. Each phone gets its own access key, which can be removed on the PC at any time.
- The camera is used for the QR code. The document scanner is a component of Google Play services and works on the phone.

Technical details: [Remote access](https://github.com/MolNi1993/Advanced-OCR/blob/main/docs/REMOTE-ACCESS.md) in the Advanced OCR repository.

## Building from source

Requires JDK 17 or later and the Android SDK (platform 36).

```bash
./gradlew :app:assembleGithubRelease
./gradlew :app:testGithubDebugUnitTest
PAIR_LINK_FILE=link.txt TEST_PDFS=a.pdf:b.pdf ./gradlew :app:testGithubDebugUnitTest --tests '*LiveTest'
```

Without `signing/signing.properties` the APK stays unsigned. The live test runs the app against a real Advanced OCR; `PAIR_LINK_FILE` names a file with the pairing link, `TEST_PDFS` two PDF files.

```
app/src/main/java/app/advancedocrremote/
  net/        pairing link, encrypted connection to the PC, transfers, discovery
  ui/         user interface (Jetpack Compose)
  Repository.kt      state of the PC, queue, saving results
  RemoteService.kt   work in the background with a notification
app/src/main/res/values*/   texts in 11 languages
app/src/test/               pairing, first start, screenshots, live test against a real PC app
```

## License

[Apache License 2.0](LICENSE). The libraries used are listed in [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).

## Known limitations

- The PC has to be switched on and Advanced OCR has to be running; the app cannot wake it up.
- Another VPN on phone or PC can block the connection. Android allows only one active VPN at a time.
- The document scanner needs Google Play services. Everything else works without them.
