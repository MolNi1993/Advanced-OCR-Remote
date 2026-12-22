<p align="center">
  <img src="docs/icon.png" width="112" alt="Значок приложения Advanced OCR Remote">
</p>

<h1 align="center">Advanced OCR Remote</h1>

<p align="center">
  <b>Сканы с поиском по тексту: обработка на вашем ПК, отправка, управление и получение – с Android-телефона</b><br>
  отправка PDF, фото и сканов · управление распознаванием · получение результатов · Wi-Fi и VPN · 11 языков · без облака
</p>

<p align="center">
  <a href="LICENSE"><img alt="Лицензия: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84">
  <a href="../../releases/latest"><img alt="Версия 1.0" src="https://img.shields.io/badge/Version-1.0-success"></a>
  <img alt="Интернет: только ваш собственный ПК" src="https://img.shields.io/badge/Internet-your%20own%20PC%20only-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <b>Русский</b> ·
  <a href="README.zh.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

Это приложение – пульт управления для [Advanced OCR](https://github.com/MolNi1993/Advanced-OCR), программы распознавания текста для Windows. Работу выполняет ПК двумя системами OCR на собственном оборудовании; телефон отправляет документы, показывает ход обработки и получает PDF с поиском по тексту. Без облака и без учётной записи: телефон общается с вашим ПК напрямую.

**Загрузка:** APK находится на [странице релизов](../../releases/latest). Нужны Android 8.0 или новее и [Advanced OCR 2.0 или новее](https://github.com/MolNi1993/Advanced-OCR/releases/latest) на ПК с Windows.

## Снимки экрана

| Сопряжение по QR-коду | Идёт распознавание | Добавление файлов |
|---|---|---|
| <img src="docs/screenshots/ru/01-pair.png" width="270" alt="Сопряжение по QR-коду"> | <img src="docs/screenshots/ru/02-running.png" width="270" alt="Идёт распознавание"> | <img src="docs/screenshots/ru/03-add.png" width="270" alt="Добавление файлов"> |

| Готовый файл | Параметры распознавания | Настройки |
|---|---|---|
| <img src="docs/screenshots/ru/04-result.png" width="270" alt="Готовый файл"> | <img src="docs/screenshots/ru/05-options.png" width="270" alt="Параметры распознавания"> | <img src="docs/screenshots/ru/06-settings.png" width="270" alt="Настройки"> |

## Возможности

- **Отправка:** PDF и изображения из любого приложения через «Поделиться», выбор файлов или фото, сканирование бумаги камерой (несколько страниц в одном PDF)
- **Управление:** старт, пауза и отмена; ход выполнения со страницей, этапом и оставшимся временем, в том числе в уведомлении
- **Очередь:** файлы, отправленные во время работы, обрабатываются сразу после неё; если ПК выключен, приложение ждёт и отправляет позже
- **Распознавание:** режим качества, языки документа, текстовый файл и отчёт о качестве – не подходя к ПК
- **Результаты:** готовые PDF автоматически сохраняются в `Загрузки/Advanced OCR`, даже в фоне; их можно открыть, переслать или забрать с ПК прежние результаты
- **11 языков:** английский, немецкий, китайский, хинди, испанский, французский, арабский, бенгальский, португальский, русский и урду, выбор при первом запуске; светлая и тёмная тема

## Подключение

| Способ | Когда | Требования |
|---|---|---|
| Wi-Fi | телефон и ПК в одной сети | нет |
| VPN, например [Tailscale](https://tailscale.com) | в дороге, без открытия порта в роутере | VPN на телефоне и ПК |

1. На ПК в Advanced OCR откройте *Настройки > Удалённый доступ (телефон)* и отметьте *Включить удалённый доступ*.
2. Если брандмауэр Windows блокирует доступ, нажмите *Разрешить …* в том же окне.
3. В приложении нажмите *Сканировать QR-код*. Это нужно только один раз.

Если вы хотите использовать Tailscale, подключите его на ПК до сопряжения – тогда его адрес войдёт в QR-код.

## Конфиденциальность и безопасность

- Приложение обращается только к сопряжённому ПК. Без рекламы, аналитики и учётной записи.
- Соединение зашифровано (TLS). Принимается только сертификат, отпечаток которого был в QR-коде.
- Код действует десять минут и для одного сопряжения. Каждый телефон получает собственный ключ, который можно в любой момент удалить на ПК.
- Камера нужна для QR-кода. Сканер документов – компонент сервисов Google Play, он работает на телефоне.

Технические подробности (на английском): [Remote access](https://github.com/MolNi1993/Advanced-OCR/blob/main/docs/REMOTE-ACCESS.md) в репозитории Advanced OCR.

## Сборка из исходного кода

Нужны JDK 17 или новее и Android SDK (платформа 36).

```bash
./gradlew :app:assembleGithubRelease
./gradlew :app:testGithubDebugUnitTest
PAIR_LINK_FILE=link.txt TEST_PDFS=a.pdf:b.pdf ./gradlew :app:testGithubDebugUnitTest --tests '*LiveTest'
```

Без `signing/signing.properties` APK остаётся неподписанным. Живой тест запускает приложение с настоящим Advanced OCR; `PAIR_LINK_FILE` указывает файл со ссылкой для сопряжения, `TEST_PDFS` – два файла PDF.

```
app/src/main/java/app/advancedocrremote/
  net/        pairing link, encrypted connection to the PC, transfers, discovery
  ui/         user interface (Jetpack Compose)
  Repository.kt      state of the PC, queue, saving results
  RemoteService.kt   work in the background with a notification
app/src/main/res/values*/   texts in 11 languages
app/src/test/               pairing, first start, screenshots, live test against a real PC app
```

## Лицензия

[Apache License 2.0](LICENSE). Используемые библиотеки перечислены в [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).

## Известные ограничения

- ПК должен быть включён, а Advanced OCR запущен; приложение не может его разбудить.
- Другой VPN на телефоне или ПК может блокировать соединение. Android допускает только один активный VPN одновременно.
- Сканеру документов нужны сервисы Google Play. Всё остальное работает и без них.
