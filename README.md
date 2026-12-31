# bilibili-downloader · B 站视频下载（iPhone / 安卓）

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Release](https://img.shields.io/github/v/release/FinnFinn1f/bilibili-downloader?label=Android%20APK)](https://github.com/FinnFinn1f/bilibili-downloader/releases/latest)

在 B 站的视频和番剧页面里下载视频或音频：把音视频合并成一个 MP4，或只下载音频。一份[用户脚本](bilibili-downloader.user.js)跑在浏览器里，iPhone 和电脑都能用；安卓另有打包好的 App，用的是同一份脚本。全部在设备上完成，不需要电脑、服务器或 root。

Download video or audio from Bilibili video and bangumi pages: it muxes video and audio into one MP4, or saves audio only. One [userscript](bilibili-downloader.user.js) runs in the browser (iPhone and desktop); Android gets a packaged app built around the same script. Everything happens on the device: no computer, no server, no root.

---

## 中文

### 选一种方式安装

| 平台 | 方式 |
|---|---|
| iPhone / iPad | Safari + [Userscripts](https://apps.apple.com/app/userscripts/id1463298887) 扩展，安装用户脚本 |
| 安卓（Android 10+） | 安装 App：到 [Releases](https://github.com/FinnFinn1f/bilibili-downloader/releases/latest) 下载 `BiliDownloader-v…apk` |
| 电脑 | Tampermonkey、Violentmonkey 等脚本扩展，安装用户脚本 |

### 安装（iPhone）

1. 在 App Store 安装 **Userscripts**（免费、开源）；其他支持用户脚本的 Safari 扩展也可以。
2. 在 iPhone 的“设置” → Safari → “扩展”里打开 Userscripts，并允许它访问 `bilibili.com`。
3. 给 Userscripts 指定一个存放脚本的目录（iCloud 云盘或“我的 iPhone”都行）。
4. 在该目录中新建文件 `bilibili-downloader.user.js`，把 [bilibili-downloader.user.js](bilibili-downloader.user.js) 的内容完整粘贴进去。用 Safari 打开[这个地址](https://raw.githubusercontent.com/FinnFinn1f/bilibili-downloader/main/bilibili-downloader.user.js)全选复制最方便。
5. 用 Safari 打开任意 B 站视频页或番剧页，右下角会出现粉色的“下载”按钮。

### 安装（安卓）

1. 用手机浏览器打开 [Releases](https://github.com/FinnFinn1f/bilibili-downloader/releases/latest) 页面，下载 `BiliDownloader-v…apk`；也可以下载后用数据线、微信、QQ 传到手机。
2. 点开它，系统会提示“不允许安装未知来源的应用”，按提示允许当前来源（浏览器或文件管理器）安装即可。
3. 需要 Android 10 或更新版本。安装包只有 50 KB 左右，没有任何第三方库。

### 怎么用

**iPhone / 电脑**：打开 B 站视频页或番剧页，点右下角的“下载”按钮。

**安卓**：打开应用，把链接粘贴到顶部地址栏点“打开”；或者在 B 站 App、浏览器里选“分享” → 本应用；也可以在点 b 站链接时选择用本应用打开。页面右下角同样会出现“下载”按钮。返回键回到上一个页面；面板打开时先点面板右上角的 × 关闭它。

面板里的三种下载方式：

| 方式 | 画质 | 说明 |
|---|---|---|
| 单文件 | 普通视频最高 720P，番剧 360P | B 站自带的“音画合一”MP4。几乎不占内存，最稳妥 |
| 下载 MP4（合并音画） | 登录后 1080P 及以上 | 把视频流和音频流下载后合并成一个文件，不转码。全程在内存里进行，视频越大越容易让浏览器闪退；超过约 300 MB 会先提醒 |
| 仅音频 | AAC | 保存为 m4a |

保存的位置：

- **iPhone**：合并完成后点“保存…”，在系统分享面板里选“存储视频”（存进“照片”App）或“存储到文件”。如果没有弹出分享面板，长按下方的链接选“下载”。单文件会在新标签页打开，点“分享 → 存储到文件”保存。
- **安卓**：文件保存到 **下载/MediaDownloader**。合并完成后自动保存并提示位置，不需要再点“保存”；单文件由应用在后台下载，开始和完成时各提示一次。

### 使用提示

- 未登录时只有 360P 和 480P；登录 B 站后可以选 1080P 及以上（iPhone 在 Safari 里登录，安卓在应用内的页面里登录，登录状态会保留）。
- 支持普通视频（`/video/BV…`、`av…`，含多 P）和番剧、影视（`/bangumi/play/ep…`、`ss…`）。多 P 可以切换分 P，番剧可以切换剧集，花絮、预告等按分区列出；文件名形如 `凡人修仙传 第1话 标题-480p.mp4`。
- 番剧的会员剧集：没有大会员时 B 站只给几分钟的试看片段，面板会提示并只提供试看的单文件；登录有大会员的账号后就能下载完整的一集。
- 合并下载期间保持屏幕常亮、不要切换 App，否则系统会暂停页面。下载中途网络卡住时，脚本会自动换用备用地址。
- 安卓上 B 站的电脑页面会整体缩小到刚好一屏宽（像手机浏览器里的“电脑版网页”），可以两指缩放；下载按钮和面板不受影响，始终保持手机上的大小。iPhone 上用 Safari 的“请求桌面网站”打开 B 站时也一样。

### 已知限制

- 脚本在桌面版 Chrome 的 B 站页面上做过端到端测试，安卓 App 在 Android 14 模拟器里测过；**都没有在真机上验证过**。遇到问题欢迎提 issue。
- 应用内登录 B 站的流程没有测过。
- 不支持课程；受 DRM 加密保护的内容无法下载，脚本会直接给出提示。

### 它是怎么做的

yt-dlp 里专门针对 B 站的那一部分的纯 JavaScript 版本：取播放信息 → 下载分离的音视频流 → 合并成一个 MP4 → 交给系统保存。不依赖任何外部库，也不需要 ffmpeg，为的是在没有 Node、内存有限的手机上也能跑。

安卓 App 是同一个脚本外面套了一个 WebView：页面加载完自动注入脚本，脚本合并好的文件通过一个很小的宿主接口交给原生代码写进“下载”目录。所以两种手机的行为和产物一致，脚本只维护一处。细节见 [android/README.md](android/README.md)。

```
bilibili-downloader.user.js                                  用户脚本（iPhone、电脑）
android/                                                     安卓 App 源码，打包时把上面的脚本复制进 assets
```

### 许可证

基于 [MIT License](LICENSE) 开源。

---

## English

### Pick your platform

| Platform | How |
|---|---|
| iPhone / iPad | Safari with the [Userscripts](https://apps.apple.com/app/userscripts/id1463298887) extension, install the userscript |
| Android (10+) | Install the app: download `BiliDownloader-v…apk` from [Releases](https://github.com/FinnFinn1f/bilibili-downloader/releases/latest) |
| Desktop | Tampermonkey, Violentmonkey or any other userscript extension, install the userscript |

### Install (iPhone)

1. Install **Userscripts** from the App Store (free and open source); any other Safari extension that runs userscripts also works.
2. In iPhone Settings → Safari → Extensions, turn on Userscripts and allow it on `bilibili.com`.
3. Pick a folder for Userscripts to keep its scripts in (iCloud Drive or On My iPhone both work).
4. In that folder create a file named `bilibili-downloader.user.js` and paste in the whole contents of [bilibili-downloader.user.js](bilibili-downloader.user.js). The easiest way is to open [this address](https://raw.githubusercontent.com/FinnFinn1f/bilibili-downloader/main/bilibili-downloader.user.js) in Safari, select all and copy.
5. Open any Bilibili video or bangumi page in Safari; a pink "下载" (Download) button appears in the bottom-right corner.

### Install (Android)

1. Open the [Releases](https://github.com/FinnFinn1f/bilibili-downloader/releases/latest) page in your phone's browser and download `BiliDownloader-v…apk`; you can also download it elsewhere and copy it over with a cable or a chat app.
2. Tap it; when Android says apps from this source are not allowed, allow the browser or file manager you are using, then install.
3. Needs Android 10 or newer. The APK is about 50 KB and contains no third-party libraries.

### Use

**iPhone / desktop**: open a Bilibili video or bangumi page and tap the download button in the bottom-right corner.

**Android**: open the app, paste a link into the address bar and tap "打开" (Go); or share a link from the Bilibili app or a browser to this app; or open bilibili.com links with it directly. The same download button appears in the page. The back button goes to the previous page; close the panel first with its × button.

The three ways to download:

| Way | Quality | Notes |
|---|---|---|
| 单文件 (single file) | up to 720p for videos, 360p for bangumi | Bilibili's own progressive MP4. Uses almost no memory, the most reliable option |
| 下载 MP4 (muxed) | 1080p and above when signed in | Downloads the video and audio streams and joins them into one file without re-encoding. Everything is held in memory, so long videos may crash the browser; you are warned above roughly 300 MB |
| 仅音频 (audio only) | AAC | Saved as m4a |

Where files go:

- **iPhone**: after muxing, tap "保存…" (Save) and pick "Save Video" (to Photos) or "Save to Files" in the share sheet. If no share sheet appears, long-press the link below and choose Download. The single file opens in a new tab; use "Share → Save to Files" there.
- **Android**: files land in **Download/MediaDownloader**. Muxed files are saved automatically with a toast telling you where; single files are downloaded by the app in the background, with a toast when they start and finish.

### Tips

- Signed out you get 360p and 480p only; sign in to Bilibili for 1080p and above (in Safari on iPhone, inside the app's page on Android; the session is kept).
- Works with regular videos (`/video/BV…`, `av…`, multi-part included) and bangumi / shows (`/bangumi/play/ep…`, `ss…`). Switch parts or episodes in the panel; trailers and extras are listed by section. Files are named like `Title 第1话 Episode title-480p.mp4`.
- Premium episodes of bangumi: without a Premium account Bilibili only serves a few minutes of preview. The panel says so and offers only that preview as a single file; sign in with a Premium account to download the whole episode.
- Keep the screen on and stay in the page while a muxed download runs, or the system suspends it. If the network stalls mid-download, the script switches to a backup address by itself.
- On Android, Bilibili's desktop page is zoomed out to fit the screen width (like "Desktop site" in a mobile browser) and you can pinch to zoom; the download button and panel are not affected and always stay at phone size. The same happens on iPhone when you open Bilibili with "Request Desktop Website" in Safari.

### Known limits

- The script was tested end to end on the desktop Chrome version of the Bilibili page, and the Android app in an Android 14 emulator; **neither has been verified on a real device**. Please open an issue if something goes wrong.
- Signing in to Bilibili inside the Android app has not been tested.
- Courses are not supported, and DRM-protected content cannot be downloaded; the script says so instead of producing a broken file.

### How it works

The Bilibili part of yt-dlp rewritten in plain JavaScript: fetch the play info → download the separate video and audio streams → join them into one MP4 → hand it to the system. It depends on no libraries and needs no ffmpeg, so it can run on a phone with limited memory and no Node.

The Android app is the same script inside a WebView: the script is injected when a page finishes loading, and finished files go through a tiny host interface to native code that writes them into the Downloads folder. Both phones therefore behave the same and produce the same files, and the script is maintained in one place. Details are in [android/README.md](android/README.md).

```
bilibili-downloader.user.js                                  the userscript (iPhone, desktop)
android/                                                     Android app source; the build copies the script above into assets
```

### License

Released under the [MIT License](LICENSE).
