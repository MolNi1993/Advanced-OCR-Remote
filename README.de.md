<p align="center">
  <img src="docs/icon.png" width="112" alt="App-Symbol von Advanced OCR Remote">
</p>

<h1 align="center">Advanced OCR Remote</h1>

<p align="center">
  <b>Scans am PC durchsuchbar machen – gesendet, gesteuert und abgeholt vom Android-Handy</b><br>
  PDFs, Fotos und Scans senden · Erkennung steuern · Ergebnisse abholen · WLAN und VPN · 11 Sprachen · keine Cloud
</p>

<p align="center">
  <a href="LICENSE"><img alt="Lizenz: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84">
  <a href="../../releases/latest"><img alt="Version 1.0" src="https://img.shields.io/badge/Version-1.0-success"></a>
  <img alt="Internet: nur zum eigenen PC" src="https://img.shields.io/badge/Internet-your%20own%20PC%20only-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.fr.md">Français</a> ·
  <b>Deutsch</b> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

Diese App ist die Fernsteuerung für [Advanced OCR](https://github.com/MolNi1993/Advanced-OCR), das Texterkennungsprogramm für Windows. Der PC erledigt die Arbeit mit zwei OCR-Systemen auf der eigenen Hardware; das Handy schickt die Dokumente, zeigt den Fortschritt und holt die durchsuchbaren PDFs zurück. Es gibt keine Cloud und kein Konto: Das Handy spricht direkt mit deinem PC.

**Download:** Die APK liegt auf der [Release-Seite](../../releases/latest). Benötigt Android 8.0 oder neuer und [Advanced OCR 2.0 oder neuer](https://github.com/MolNi1993/Advanced-OCR/releases/latest) auf einem Windows-PC.

## Bildschirmfotos

| Koppeln per QR-Code | Erkennung läuft | Dateien hinzufügen |
|---|---|---|
| <img src="docs/screenshots/de/01-pair.png" width="270" alt="Koppeln per QR-Code"> | <img src="docs/screenshots/de/02-running.png" width="270" alt="Erkennung läuft"> | <img src="docs/screenshots/de/03-add.png" width="270" alt="Dateien hinzufügen"> |

| Fertige Datei | Optionen der Erkennung | Einstellungen |
|---|---|---|
| <img src="docs/screenshots/de/04-result.png" width="270" alt="Fertige Datei"> | <img src="docs/screenshots/de/05-options.png" width="270" alt="Optionen der Erkennung"> | <img src="docs/screenshots/de/06-settings.png" width="270" alt="Einstellungen"> |

## Funktionen

- **Senden:** PDFs und Bilder aus jeder anderen App teilen, Dateien oder Fotos wählen oder Papier mit der Kamera scannen (mehrere Seiten als eine PDF)
- **Steuern:** Start, Pause und Abbruch; Fortschritt mit Seite, Arbeitsschritt und Restzeit, auch als Benachrichtigung
- **Warteschlange:** Was während eines Durchgangs ankommt, folgt direkt danach; ist der PC aus, wartet die App und sendet später
- **Erkennung:** Qualitätsmodus, Dokumentsprachen, Textdatei und Qualitätsbericht wählen, ohne zum PC zu gehen
- **Ergebnisse:** Fertige PDFs landen von selbst unter `Downloads/Advanced OCR`, auch im Hintergrund; öffnen, teilen oder ältere Ergebnisse vom PC holen
- **11 Sprachen:** Englisch, Deutsch, Mandarin, Hindi, Spanisch, Französisch, Arabisch, Bengalisch, Portugiesisch, Russisch und Urdu, Auswahl beim ersten Start; helles und dunkles Design

## Verbinden

| Weg | Wann | Voraussetzung |
|---|---|---|
| WLAN | Handy und PC im selben Netz | keine |
| VPN, z. B. [Tailscale](https://tailscale.com) | unterwegs, ohne Portfreigabe im Router | VPN auf Handy und PC |

1. Am PC in Advanced OCR *Einstellungen > Fernzugriff (Handy)* öffnen und *Fernzugriff einschalten* anhaken.
2. Sperrt die Windows-Firewall den Zugriff, im selben Fenster auf *Freigeben …* klicken.
3. In der App *QR-Code scannen* antippen. Das ist nur einmal nötig.

Wer Tailscale nutzen will, verbindet es am PC vor dem Koppeln. Dann steht die Adresse schon im QR-Code.

## Datenschutz und Sicherheit

- Die App spricht nur mit dem gekoppelten PC. Keine Werbung, keine Auswertung, kein Konto.
- Die Verbindung ist verschlüsselt (TLS). Die App akzeptiert nur das Zertifikat, dessen Fingerabdruck im QR-Code stand.
- Der Code gilt zehn Minuten und für eine Kopplung. Jedes Handy bekommt einen eigenen Schlüssel, der sich am PC jederzeit entfernen lässt.
- Die Kamera dient zum Scannen des QR-Codes. Der Dokumentscanner ist ein Bestandteil der Google-Play-Dienste und arbeitet auf dem Handy.

Technische Einzelheiten: [Fernzugriff](https://github.com/MolNi1993/Advanced-OCR/blob/main/docs/FERNZUGRIFF.md) im Repository von Advanced OCR.

## Selbst bauen

Benötigt JDK 17 oder neuer und das Android-SDK (Plattform 36).

```bash
./gradlew :app:assembleGithubRelease
./gradlew :app:testGithubDebugUnitTest
PAIR_LINK_FILE=link.txt TEST_PDFS=a.pdf:b.pdf ./gradlew :app:testGithubDebugUnitTest --tests '*LiveTest'
```

Ohne `signing/signing.properties` bleibt die APK unsigniert. Der Live-Test lässt die App gegen ein echtes Advanced OCR laufen; `PAIR_LINK_FILE` nennt eine Datei mit dem Kopplungslink, `TEST_PDFS` zwei PDF-Dateien.

```
app/src/main/java/app/advancedocrremote/
  net/        pairing link, encrypted connection to the PC, transfers, discovery
  ui/         user interface (Jetpack Compose)
  Repository.kt      state of the PC, queue, saving results
  RemoteService.kt   work in the background with a notification
app/src/main/res/values*/   texts in 11 languages
app/src/test/               pairing, first start, screenshots, live test against a real PC app
```

## Lizenz

[Apache License 2.0](LICENSE). Die verwendeten Bibliotheken stehen in [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).

## Bekannte Grenzen

- Der PC muss eingeschaltet sein und Advanced OCR laufen; die App kann ihn nicht wecken.
- Ein anderes VPN auf Handy oder PC kann die Verbindung sperren. Android erlaubt nur ein aktives VPN zur gleichen Zeit.
- Der Dokumentscanner braucht die Google-Play-Dienste. Alles andere funktioniert auch ohne.
