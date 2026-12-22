<p align="center">
  <img src="docs/icon.png" width="112" alt="Advanced OCR Remote 应用图标">
</p>

<h1 align="center">Advanced OCR Remote</h1>

<p align="center">
  <b>在电脑上把扫描件变成可搜索的文件——用 Android 手机发送、控制和取回</b><br>
  发送 PDF、照片和扫描件 · 控制识别 · 取回结果 · Wi-Fi 与 VPN · 11 种语言 · 无需云端
</p>

<p align="center">
  <a href="LICENSE"><img alt="许可证：Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84">
  <a href="../../releases/latest"><img alt="版本 1.0" src="https://img.shields.io/badge/Version-1.0-success"></a>
  <img alt="联网：仅连接您自己的电脑" src="https://img.shields.io/badge/Internet-your%20own%20PC%20only-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <b>中文</b> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

本应用是 Windows 文字识别程序 [Advanced OCR](https://github.com/MolNi1993/Advanced-OCR) 的遥控器。电脑用自身硬件上的两个 OCR 引擎完成识别；手机负责发送文档、显示进度并取回可搜索的 PDF。没有云端，也不需要账号：手机直接与您的电脑通信。

**下载：** APK 位于[发布页面](../../releases/latest)。需要 Android 8.0 或更高版本，以及 Windows 电脑上的 [Advanced OCR 2.0 或更高版本](https://github.com/MolNi1993/Advanced-OCR/releases/latest)。

## 屏幕截图

| 扫描二维码配对 | 正在识别 | 添加文件 |
|---|---|---|
| <img src="docs/screenshots/zh/01-pair.png" width="270" alt="扫描二维码配对"> | <img src="docs/screenshots/zh/02-running.png" width="270" alt="正在识别"> | <img src="docs/screenshots/zh/03-add.png" width="270" alt="添加文件"> |

| 完成的文件 | 识别选项 | 设置 |
|---|---|---|
| <img src="docs/screenshots/zh/04-result.png" width="270" alt="完成的文件"> | <img src="docs/screenshots/zh/05-options.png" width="270" alt="识别选项"> | <img src="docs/screenshots/zh/06-settings.png" width="270" alt="设置"> |

## 功能

- **发送：** 从任何应用分享 PDF 和图像，选择文件或照片，或用相机扫描纸张（多页合成一个 PDF）
- **控制：** 开始、暂停和取消；显示页码、步骤和剩余时间，也可在通知中查看
- **随时排队：** 电脑忙碌时发送的文件会在之后立即处理；如果电脑关机，应用会等待并稍后发送
- **识别：** 无需走到电脑前即可选择质量模式、文档语言、文本文件和质量报告
- **结果：** 完成的 PDF 会自动保存到 `下载/Advanced OCR`，在后台也可以；可打开、分享，或取回电脑上的旧结果
- **11 种语言：** 英语、德语、中文、印地语、西班牙语、法语、阿拉伯语、孟加拉语、葡萄牙语、俄语和乌尔都语，首次启动时选择；浅色和深色主题

## 连接

| 方式 | 适用场合 | 要求 |
|---|---|---|
| Wi-Fi | 手机和电脑在同一网络 | 无 |
| VPN，例如 [Tailscale](https://tailscale.com) | 外出时，无需在路由器上开放端口 | 手机和电脑上都有 VPN |

1. 在电脑上的 Advanced OCR 中打开*设置 > 远程访问（手机）*，勾选*开启远程访问*。
2. 如果 Windows 防火墙阻止访问，请在同一窗口中点击*允许…*。
3. 在应用中点按*扫描二维码*。只需一次。

如果想使用 Tailscale，请在配对前先在电脑上连接，这样它的地址会包含在二维码中。

## 隐私与安全

- 应用只与已配对的电脑通信。没有广告，没有分析，没有账号。
- 连接经过加密 (TLS)。应用只接受指纹包含在二维码中的证书。
- 该码有效期为十分钟，仅可配对一次。每部手机都有自己的访问密钥，可随时在电脑上移除。
- 相机用于扫描二维码。文档扫描器是 Google Play 服务的组件，在手机上运行。

技术细节（英文）：Advanced OCR 仓库中的 [Remote access](https://github.com/MolNi1993/Advanced-OCR/blob/main/docs/REMOTE-ACCESS.md)。

## 从源代码构建

需要 JDK 17 或更高版本以及 Android SDK（平台 36）。

```bash
./gradlew :app:assembleGithubRelease
./gradlew :app:testGithubDebugUnitTest
PAIR_LINK_FILE=link.txt TEST_PDFS=a.pdf:b.pdf ./gradlew :app:testGithubDebugUnitTest --tests '*LiveTest'
```

没有 `signing/signing.properties` 时，APK 不会签名。实时测试会让应用连接真实的 Advanced OCR；`PAIR_LINK_FILE` 指定包含配对链接的文件，`TEST_PDFS` 指定两个 PDF 文件。

```
app/src/main/java/app/advancedocrremote/
  net/        pairing link, encrypted connection to the PC, transfers, discovery
  ui/         user interface (Jetpack Compose)
  Repository.kt      state of the PC, queue, saving results
  RemoteService.kt   work in the background with a notification
app/src/main/res/values*/   texts in 11 languages
app/src/test/               pairing, first start, screenshots, live test against a real PC app
```

## 许可证

[Apache License 2.0](LICENSE)。所用的库列在 [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md) 中。

## 已知限制

- 电脑必须开机并运行 Advanced OCR；应用无法唤醒电脑。
- 手机或电脑上的其他 VPN 可能会阻止连接。Android 同一时间只允许一个活动的 VPN。
- 文档扫描器需要 Google Play 服务，其他功能不需要。
