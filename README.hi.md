<p align="center">
  <img src="docs/icon.png" width="112" alt="Advanced OCR Remote ऐप आइकन">
</p>

<h1 align="center">Advanced OCR Remote</h1>

<p align="center">
  <b>अपने पीसी पर स्कैन को खोजने योग्य बनाएँ – Android फ़ोन से भेजें, नियंत्रित करें और वापस पाएँ</b><br>
  PDF, फ़ोटो और स्कैन भेजें · पहचान नियंत्रित करें · परिणाम वापस पाएँ · वाई-फ़ाई और VPN · 11 भाषाएँ · बिना क्लाउड
</p>

<p align="center">
  <a href="LICENSE"><img alt="लाइसेंस: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84">
  <a href="../../releases/latest"><img alt="संस्करण 1.0" src="https://img.shields.io/badge/Version-1.0-success"></a>
  <img alt="इंटरनेट: केवल आपका अपना पीसी" src="https://img.shields.io/badge/Internet-your%20own%20PC%20only-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <b>हिन्दी</b>
</p>

---

यह ऐप Windows के पाठ-पहचान प्रोग्राम [Advanced OCR](https://github.com/MolNi1993/Advanced-OCR) का रिमोट कंट्रोल है। काम पीसी अपने हार्डवेयर पर दो OCR इंजनों से करता है; फ़ोन दस्तावेज़ भेजता है, प्रगति दिखाता है और खोजने योग्य PDF वापस लाता है। न क्लाउड, न खाता: फ़ोन सीधे आपके पीसी से बात करता है।

**डाउनलोड:** APK [रिलीज़ पृष्ठ](../../releases/latest) पर है। Android 8.0 या नया और Windows पीसी पर [Advanced OCR 2.0 या नया](https://github.com/MolNi1993/Advanced-OCR/releases/latest) आवश्यक है।

## स्क्रीनशॉट

| QR कोड से जोड़ना | पहचान जारी | फ़ाइलें जोड़ना |
|---|---|---|
| <img src="docs/screenshots/hi/01-pair.png" width="270" alt="QR कोड से जोड़ना"> | <img src="docs/screenshots/hi/02-running.png" width="270" alt="पहचान जारी"> | <img src="docs/screenshots/hi/03-add.png" width="270" alt="फ़ाइलें जोड़ना"> |

| पूर्ण फ़ाइल | पहचान के विकल्प | सेटिंग्स |
|---|---|---|
| <img src="docs/screenshots/hi/04-result.png" width="270" alt="पूर्ण फ़ाइल"> | <img src="docs/screenshots/hi/05-options.png" width="270" alt="पहचान के विकल्प"> | <img src="docs/screenshots/hi/06-settings.png" width="270" alt="सेटिंग्स"> |

## विशेषताएँ

- **भेजें:** किसी भी ऐप से PDF और छवियाँ शेयर करें, फ़ाइलें या फ़ोटो चुनें, या कैमरे से काग़ज़ स्कैन करें (कई पृष्ठ एक PDF में)
- **नियंत्रण:** शुरू करना, रोकना और रद्द करना; पृष्ठ, चरण और शेष समय के साथ प्रगति, सूचना में भी
- **कतार:** पीसी के व्यस्त रहते भेजी गई फ़ाइलें तुरंत बाद प्रोसेस होती हैं; पीसी बंद हो तो ऐप प्रतीक्षा करता है और बाद में भेजता है
- **पहचान:** पीसी तक जाए बिना गुणवत्ता मोड, दस्तावेज़ की भाषाएँ, टेक्स्ट फ़ाइल और गुणवत्ता रिपोर्ट चुनें
- **परिणाम:** पूर्ण PDF अपने-आप `डाउनलोड/Advanced OCR` में सहेजी जाती हैं, पृष्ठभूमि में भी; उन्हें खोलें, शेयर करें या पीसी से पुराने परिणाम लाएँ
- **11 भाषाएँ:** अंग्रेज़ी, जर्मन, मंदारिन, हिन्दी, स्पेनिश, फ़्रेंच, अरबी, बांग्ला, पुर्तगाली, रूसी और उर्दू, पहली बार शुरू करने पर चुनें; हल्की और गहरी थीम

## जोड़ना

| तरीका | कब | आवश्यकता |
|---|---|---|
| वाई-फ़ाई | फ़ोन और पीसी एक ही नेटवर्क में | कोई नहीं |
| VPN, जैसे [Tailscale](https://tailscale.com) | बाहर, राउटर में पोर्ट खोले बिना | फ़ोन और पीसी पर VPN |

1. पीसी पर Advanced OCR में *सेटिंग्स > रिमोट एक्सेस (फ़ोन)* खोलें और *रिमोट एक्सेस चालू करें* पर टिक करें।
2. अगर Windows फ़ायरवॉल रोकता है, तो उसी विंडो में *अनुमति दें …* पर क्लिक करें।
3. ऐप में *QR कोड स्कैन करें* दबाएँ। यह केवल एक बार ज़रूरी है।

Tailscale का उपयोग करना हो तो उसे जोड़ने से पहले पीसी पर चालू करें, ताकि उसका पता QR कोड में आ जाए।

## गोपनीयता और सुरक्षा

- ऐप केवल जोड़े गए पीसी से संपर्क करता है। न विज्ञापन, न विश्लेषण, न खाता।
- कनेक्शन एन्क्रिप्टेड है (TLS)। ऐप केवल वही प्रमाणपत्र मानता है जिसका फ़िंगरप्रिंट QR कोड में था।
- कोड दस मिनट और एक बार जोड़ने के लिए मान्य है। हर फ़ोन को अपनी एक्सेस कुंजी मिलती है, जिसे पीसी पर कभी भी हटाया जा सकता है।
- कैमरा QR कोड के लिए है। दस्तावेज़ स्कैनर Google Play सेवाओं का घटक है और फ़ोन पर ही काम करता है।

तकनीकी विवरण (अंग्रेज़ी में): Advanced OCR रिपॉज़िटरी में [Remote access](https://github.com/MolNi1993/Advanced-OCR/blob/main/docs/REMOTE-ACCESS.md)।

## सोर्स से बनाना

JDK 17 या नया और Android SDK (प्लेटफ़ॉर्म 36) आवश्यक है।

```bash
./gradlew :app:assembleGithubRelease
./gradlew :app:testGithubDebugUnitTest
PAIR_LINK_FILE=link.txt TEST_PDFS=a.pdf:b.pdf ./gradlew :app:testGithubDebugUnitTest --tests '*LiveTest'
```

`signing/signing.properties` के बिना APK अहस्ताक्षरित रहता है। लाइव टेस्ट ऐप को असली Advanced OCR के साथ चलाता है; `PAIR_LINK_FILE` में पेयरिंग लिंक वाली फ़ाइल और `TEST_PDFS` में दो PDF फ़ाइलें दी जाती हैं।

```
app/src/main/java/app/advancedocrremote/
  net/        pairing link, encrypted connection to the PC, transfers, discovery
  ui/         user interface (Jetpack Compose)
  Repository.kt      state of the PC, queue, saving results
  RemoteService.kt   work in the background with a notification
app/src/main/res/values*/   texts in 11 languages
app/src/test/               pairing, first start, screenshots, live test against a real PC app
```

## लाइसेंस

[Apache License 2.0](LICENSE)। उपयोग की गई लाइब्रेरी [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md) में सूचीबद्ध हैं।

## ज्ञात सीमाएँ

- पीसी चालू होना चाहिए और Advanced OCR चल रहा होना चाहिए; ऐप उसे जगा नहीं सकता।
- फ़ोन या पीसी पर दूसरा VPN कनेक्शन रोक सकता है। Android एक समय में केवल एक सक्रिय VPN की अनुमति देता है।
- दस्तावेज़ स्कैनर के लिए Google Play सेवाएँ चाहिए। बाकी सब उनके बिना भी चलता है।
