<p align="center">
  <img src="docs/icon.png" width="112" alt="Icône de l’application Advanced OCR Remote">
</p>

<h1 align="center">Advanced OCR Remote</h1>

<p align="center">
  <b>Rendre vos scans consultables sur votre PC – envoyés, pilotés et récupérés depuis votre téléphone Android</b><br>
  envoyer PDF, photos et scans · piloter la reconnaissance · récupérer les résultats · Wi-Fi et VPN · 11 langues · sans cloud
</p>

<p align="center">
  <a href="LICENSE"><img alt="Licence : Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84">
  <a href="../../releases/latest"><img alt="Version 1.0" src="https://img.shields.io/badge/Version-1.0-success"></a>
  <img alt="Internet : uniquement votre propre PC" src="https://img.shields.io/badge/Internet-your%20own%20PC%20only-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <b>Français</b> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

Cette application est la télécommande d’[Advanced OCR](https://github.com/MolNi1993/Advanced-OCR), le programme de reconnaissance de texte pour Windows. Le PC fait le travail avec deux moteurs OCR sur son propre matériel ; le téléphone envoie les documents, affiche la progression et récupère les PDF consultables. Pas de cloud, pas de compte : le téléphone communique directement avec votre PC.

**Téléchargement :** l’APK se trouve sur la [page des versions](../../releases/latest). Nécessite Android 8.0 ou ultérieur et [Advanced OCR 2.0 ou ultérieur](https://github.com/MolNi1993/Advanced-OCR/releases/latest) sur un PC Windows.

## Captures d’écran

| Appairage par code QR | Reconnaissance en cours | Ajout de fichiers |
|---|---|---|
| <img src="docs/screenshots/fr/01-pair.png" width="270" alt="Appairage par code QR"> | <img src="docs/screenshots/fr/02-running.png" width="270" alt="Reconnaissance en cours"> | <img src="docs/screenshots/fr/03-add.png" width="270" alt="Ajout de fichiers"> |

| Fichier terminé | Options de reconnaissance | Paramètres |
|---|---|---|
| <img src="docs/screenshots/fr/04-result.png" width="270" alt="Fichier terminé"> | <img src="docs/screenshots/fr/05-options.png" width="270" alt="Options de reconnaissance"> | <img src="docs/screenshots/fr/06-settings.png" width="270" alt="Paramètres"> |

## Fonctions

- **Envoyer :** partager des PDF et des images depuis n’importe quelle application, choisir des fichiers ou des photos, ou scanner du papier avec l’appareil photo (plusieurs pages en un seul PDF)
- **Piloter :** démarrer, mettre en pause et annuler ; progression avec page, étape et temps restant, aussi en notification
- **File d’attente :** ce qui arrive pendant un traitement est traité juste après ; si le PC est éteint, l’application attend et envoie plus tard
- **Reconnaissance :** choisir le mode de qualité, les langues du document, le fichier texte et le rapport de qualité sans aller au PC
- **Résultats :** les PDF terminés sont enregistrés automatiquement dans `Téléchargements/Advanced OCR`, même en arrière-plan ; les ouvrir, les partager ou récupérer d’anciens résultats sur le PC
- **11 langues :** anglais, allemand, mandarin, hindi, espagnol, français, arabe, bengali, portugais, russe et ourdou, au choix au premier démarrage ; thème clair et sombre

## Connexion

| Voie | Quand | Condition |
|---|---|---|
| Wi-Fi | téléphone et PC sur le même réseau | aucune |
| VPN, p. ex. [Tailscale](https://tailscale.com) | en déplacement, sans ouvrir de port sur le routeur | VPN sur le téléphone et le PC |

1. Sur le PC, dans Advanced OCR, ouvrez *Paramètres > Accès à distance (téléphone)* et cochez *Activer l’accès à distance*.
2. Si le pare-feu Windows bloque l’accès, cliquez sur *Autoriser …* dans la même fenêtre.
3. Dans l’application, touchez *Scanner le code QR*. Une seule fois suffit.

Pour utiliser Tailscale, connectez-le sur le PC avant l’appairage : son adresse figure alors dans le code QR.

## Confidentialité et sécurité

- L’application ne contacte que le PC appairé. Pas de publicité, pas d’analyse, pas de compte.
- La connexion est chiffrée (TLS). L’application n’accepte que le certificat dont l’empreinte figurait dans le code QR.
- Le code est valable dix minutes et pour un seul appairage. Chaque téléphone reçoit sa propre clé d’accès, qui peut être retirée sur le PC à tout moment.
- L’appareil photo sert à lire le code QR. Le scanner de documents est un composant des services Google Play et fonctionne sur le téléphone.

Détails techniques (en anglais) : [Remote access](https://github.com/MolNi1993/Advanced-OCR/blob/main/docs/REMOTE-ACCESS.md) dans le dépôt d’Advanced OCR.

## Compiler soi-même

Nécessite JDK 17 ou ultérieur et le SDK Android (plateforme 36).

```bash
./gradlew :app:assembleGithubRelease
./gradlew :app:testGithubDebugUnitTest
PAIR_LINK_FILE=link.txt TEST_PDFS=a.pdf:b.pdf ./gradlew :app:testGithubDebugUnitTest --tests '*LiveTest'
```

Sans `signing/signing.properties`, l’APK reste non signé. Le test en conditions réelles fait fonctionner l’application avec un véritable Advanced OCR ; `PAIR_LINK_FILE` désigne un fichier contenant le lien d’appairage, `TEST_PDFS` deux fichiers PDF.

```
app/src/main/java/app/advancedocrremote/
  net/        pairing link, encrypted connection to the PC, transfers, discovery
  ui/         user interface (Jetpack Compose)
  Repository.kt      state of the PC, queue, saving results
  RemoteService.kt   work in the background with a notification
app/src/main/res/values*/   texts in 11 languages
app/src/test/               pairing, first start, screenshots, live test against a real PC app
```

## Licence

[Licence Apache 2.0](LICENSE). Les bibliothèques utilisées sont énumérées dans [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).

## Limites connues

- Le PC doit être allumé et Advanced OCR en marche ; l’application ne peut pas le réveiller.
- Un autre VPN sur le téléphone ou le PC peut bloquer la connexion. Android n’autorise qu’un seul VPN actif à la fois.
- Le scanner de documents nécessite les services Google Play. Tout le reste fonctionne sans eux.
