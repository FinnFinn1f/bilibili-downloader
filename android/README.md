# 安卓 App（开发说明）· Android app (developer notes)

**[中文](#中文)** | **[English](#english)**

安装包在 [Releases](https://github.com/FinnFinn1f/bilibili-downloader/releases/latest) 页面下载，不放进代码库。安装和使用方法见仓库首页的 [README](../README.md)。

Released APKs live on the [Releases](https://github.com/FinnFinn1f/bilibili-downloader/releases/latest) page, not in the repository. See the top-level [README](../README.md) for installing and using the app.

---

## 中文

### 它是怎么拼起来的

一个没有任何第三方依赖的 Java 工程：`MainActivity` 用桌面版 Chrome 的标识打开 B 站，页面加载完就注入 assets 里的用户脚本，脚本合并好的文件通过 `host.js` 暴露的 `window.__biliDownloaderHost` 交给原生代码写进“下载/MediaDownloader”。

```
app/src/main/java/com/finnfinn/bilidownloader/MainActivity.java   WebView、脚本注入、保存桥、单文件下载
app/src/main/assets/bilibili-downloader.user.js                   用户脚本的副本，和仓库根目录的是同一份
app/src/main/assets/host.js                                       安卓侧适配：实现脚本需要的 window.__biliDownloaderHost
```

两个在真机上会遇到、已经处理掉的坑：

- B 站电脑页面的自然宽度是 1100 像素（视频页不写视口、番剧页写成屏幕宽度，加载完还会再改一次）。`MainActivity` 把视口固定成 1100 并打开“缩放适配”，整页缩小到一屏宽、可两指缩放；脚本自己的按钮和面板会反向补偿这个缩放，始终保持手机上的大小。
- 系统下载器（DownloadManager）只在“已验证可上网”的网络上工作，连不上验证服务器的手机上任务会永远等待。所以单文件由应用自己用 HttpURLConnection 下载。

### 构建

需要 JDK 17 和 Android SDK（platform 35）。用 Android Studio 打开本目录直接运行，或者命令行：

```
./gradlew assembleRelease     # Windows: gradlew.bat assembleRelease
```

产物在 `app/build/outputs/apk/release/app-release.apk`。release 构建用的是本机调试密钥签名（`~/.android/debug.keystore`），所以在同一台电脑上打的新版本可以直接覆盖安装；要上应用商店再换成正式密钥。

### 发新版

1. 改 `app/build.gradle` 里的 `versionCode` 和 `versionName`。
2. 如果脚本有改动，把根目录的 `bilibili-downloader.user.js` 复制到 `app/src/main/assets/` 覆盖。
3. `./gradlew assembleRelease`，把产物改名为 `BiliDownloader-v<版本号>.apk`。
4. 在 GitHub 上新建 Release、打上对应版本的 tag，把 APK 作为附件上传。APK 不要提交进仓库。

---

## English

### How it fits together

A Java project with no third-party dependencies: `MainActivity` opens Bilibili with a desktop Chrome user agent, injects the userscript from assets when a page finishes loading, and the script hands finished files to native code through `window.__biliDownloaderHost` (implemented in `host.js`), which writes them into Download/MediaDownloader.

```
app/src/main/java/com/finnfinn/bilidownloader/MainActivity.java   WebView, script injection, save bridge, single-file download
app/src/main/assets/bilibili-downloader.user.js                   copy of the userscript; same file as the repository root
app/src/main/assets/host.js                                       Android side of window.__biliDownloaderHost
```

Two pitfalls that also show up on real phones, already handled:

- Bilibili's desktop page is naturally 1100 px wide (the video page sets no viewport, the bangumi page says device-width, and the page re-sets it after load). `MainActivity` pins the viewport to 1100 and turns on overview mode, so the whole page is zoomed out to the screen width and supports pinch zoom; the userscript's own button and panel compensate for that zoom and always stay at phone size.
- The system DownloadManager only runs on networks Android has validated, so on phones that cannot reach the validation server a job waits forever. The app therefore downloads single files itself with HttpURLConnection.

### Build

You need JDK 17 and the Android SDK (platform 35). Open this folder in Android Studio and run, or on the command line:

```
./gradlew assembleRelease     # Windows: gradlew.bat assembleRelease
```

The APK ends up in `app/build/outputs/apk/release/`. Release builds are signed with the local debug key (`~/.android/debug.keystore`), so new builds from the same computer install over older ones; switch to a real key before publishing to a store.

### Cutting a release

1. Bump `versionCode` and `versionName` in `app/build.gradle`.
2. If the script changed, copy the root `bilibili-downloader.user.js` over the copy in `app/src/main/assets/`.
3. Run `./gradlew assembleRelease` and rename the result to `BiliDownloader-v<version>.apk`.
4. Create a GitHub Release with a matching tag and upload the APK as an asset. Do not commit APKs to the repository.
