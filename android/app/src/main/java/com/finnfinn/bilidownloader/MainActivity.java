package com.finnfinn.bilidownloader;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.ConsoleMessage;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 把 B 站用户脚本装进一个 WebView。
 *
 * 页面加载完就自动注入 assets 里的用户脚本（和 iPhone 版是同一份），脚本里合并好的文件
 * 通过 {@link Bridge} 交给这里写进“下载/MediaDownloader”；单文件直链由 {@link #downloadUrl} 自己下载。
 */
public class MainActivity extends Activity {
    private static final String TAG = "BiliDownloader";
    private static final String HOME = "https://www.bilibili.com/";
    private static final String SUB_DIR = "MediaDownloader";
    // 用桌面版 Chrome 的标识，B 站才会给出桌面页面（用户脚本只适配了桌面页面）
    private static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36";
    // 和用户脚本的 @match 保持一致
    private static final String[] SCRIPT_PAGES = {
            "https://www.bilibili.com/video/",
            "https://www.bilibili.com/bangumi/play/",
            "https://m.bilibili.com/video/",
    };
    private static final Pattern BILIBILI_LINK =
            Pattern.compile("https?://(?:www\\.|m\\.)?bilibili\\.com/[^\\s\"<>]+");

    private WebView web;
    private EditText address;
    private ProgressBar progress;
    private String hostJs = "";
    private String userJs = "";

    // 正在写入的临时文件；Bridge 的方法都在同一个后台线程上顺序执行
    private FileOutputStream partOut;
    private File partFile;
    private String partName;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        address = findViewById(R.id.address);
        progress = findViewById(R.id.progress);
        web = findViewById(R.id.web);
        hostJs = readAsset("host.js");
        userJs = readAsset("bilibili-downloader.user.js");
        setupWebView();
        setupAddressBar();
        if (state == null) {
            String url = urlFromIntent(getIntent());
            web.loadUrl(url != null ? url : HOME);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String url = urlFromIntent(intent);
        if (url != null) web.loadUrl(url);
    }

    /** 其他应用“分享”过来的一段文字，或者直接点开的 B 站链接 */
    private String urlFromIntent(Intent intent) {
        if (intent == null) return null;
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            Matcher m = BILIBILI_LINK.matcher(String.valueOf(intent.getStringExtra(Intent.EXTRA_TEXT)));
            return m.find() ? m.group() : null;
        }
        Uri data = intent.getData();
        String host = data == null || data.getHost() == null ? "" : data.getHost().toLowerCase();
        boolean ours = host.equals("bilibili.com") || host.endsWith(".bilibili.com");
        return ours ? data.toString() : null;
    }

    private void setupWebView() {
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setUserAgentString(USER_AGENT);
        // 像手机浏览器里的“电脑版网页”：整页缩小到刚好一屏宽，可以两指缩放。
        // 脚本自己的按钮和面板会反向补偿这个缩放，始终保持手机上的大小
        web.getSettings().setUseWideViewPort(true);
        web.getSettings().setLoadWithOverviewMode(true);
        web.getSettings().setSupportZoom(true);
        web.getSettings().setBuiltInZoomControls(true);
        web.getSettings().setDisplayZoomControls(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        if (isAppDebuggable()) WebView.setWebContentsDebuggingEnabled(true); // chrome://inspect 排查问题用
        web.addJavascriptInterface(new Bridge(), "__android");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false; // 所有链接都在应用内打开
            }

            @Override
            public void doUpdateVisitedHistory(WebView view, String url, boolean isReload) {
                address.setText(url); // 单页应用内部跳转时地址栏跟着变
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                injectScripts(url);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) toast(getString(R.string.load_error, error.getDescription()));
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progress.setVisibility(newProgress >= 100 ? View.INVISIBLE : View.VISIBLE);
                progress.setProgress(newProgress);
            }

            @Override
            public boolean onConsoleMessage(ConsoleMessage message) {
                Log.d(TAG, message.message() + " @" + message.lineNumber());
                return true;
            }
        });
    }

    /** 只在用户脚本 @match 的页面上注入；先装宿主接口，再装脚本（脚本自己会防止重复注入） */
    private void injectScripts(String url) {
        if (url == null || hostJs.isEmpty() || userJs.isEmpty()) return;
        boolean match = false;
        for (String prefix : SCRIPT_PAGES) {
            if (url.startsWith(prefix)) { match = true; break; }
        }
        if (!match) return;
        // B 站电脑页面的自然宽度是 1100 像素（视频页不写视口、番剧页写成屏幕宽度，加载完还会再改一次）。
        // 统一固定成 1100 且不限制缩放，WebView 才会把整页缩小到一屏宽；页面再改回去时立刻改回来
        web.evaluateJavascript("(function(){var want='width=1100';"
                + "var apply=function(){var m=document.querySelector('meta[name=viewport]');"
                + "if(!m){m=document.createElement('meta');m.name='viewport';(document.head||document.documentElement).appendChild(m);}"
                + "if(m.content!==want)m.content=want;};apply();"
                + "if(!window.__viewportGuard){window.__viewportGuard=new MutationObserver(apply);"
                + "window.__viewportGuard.observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['content']});}})()", null);
        web.evaluateJavascript(hostJs, null);
        web.evaluateJavascript(userJs, null);
        web.evaluateJavascript("(function(){var v=window.visualViewport;return JSON.stringify({inner:[innerWidth,innerHeight],"
                + "visual:v?[v.width,v.height,v.scale]:null,scroll:document.documentElement.scrollWidth,dpr:devicePixelRatio,"
                + "fab:!!window.__biliDownloader})})()", value -> Log.d(TAG, "viewport " + value + " @ " + url));
    }

    private void setupAddressBar() {
        address.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_GO) return false;
            openAddress();
            return true;
        });
        findViewById(R.id.go).setOnClickListener(v -> openAddress());
    }

    private void openAddress() {
        String text = address.getText().toString().trim();
        if (text.isEmpty()) return;
        if (!text.startsWith("http://") && !text.startsWith("https://")) text = "https://" + text;
        ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(address.getWindowToken(), 0);
        web.loadUrl(text);
    }

    /** 页面通过 window.__android 调用这些方法 */
    private final class Bridge {
        @JavascriptInterface
        public void toast(String text) {
            MainActivity.this.toast(text);
        }

        /** 开始保存一个文件：先写进缓存目录，收尾时再搬进“下载” */
        @JavascriptInterface
        public boolean begin(String name, long size) {
            try {
                discardPart();
                File dir = new File(getCacheDir(), "parts");
                if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("cannot create " + dir);
                partFile = new File(dir, System.currentTimeMillis() + ".part");
                partOut = new FileOutputStream(partFile);
                partName = safeName(name);
                return true;
            } catch (IOException e) {
                Log.e(TAG, "begin failed", e);
                discardPart();
                return false;
            }
        }

        @JavascriptInterface
        public boolean chunk(String base64) {
            FileOutputStream out = partOut;
            if (out == null) return false;
            try {
                out.write(Base64.decode(base64, Base64.DEFAULT));
                return true;
            } catch (IOException | IllegalArgumentException e) {
                Log.e(TAG, "chunk failed", e);
                return false;
            }
        }

        /** 把写好的文件搬进“下载”目录，返回给页面显示的位置；失败返回 null */
        @JavascriptInterface
        public String finish(String mime) {
            try {
                if (partOut == null || partFile == null) return null;
                partOut.close();
                partOut = null;
                String where = publish(partFile, partName, mime);
                if (where != null) toast(getString(R.string.saved_to, where));
                else toast(getString(R.string.save_failed, partName));
                return where;
            } catch (Exception e) {
                Log.e(TAG, "finish failed", e);
                toast(getString(R.string.save_failed, e.getMessage()));
                return null;
            } finally {
                discardPart();
            }
        }

        /** 单文件直链：在后台线程里下载，完成后提示保存位置 */
        @JavascriptInterface
        public void downloadUrl(String url, String name) {
            MainActivity.this.downloadUrl(url, safeName(name));
        }
    }

    private void discardPart() {
        if (partOut != null) {
            try { partOut.close(); } catch (IOException ignored) { }
            partOut = null;
        }
        if (partFile != null && partFile.exists()) partFile.delete();
        partFile = null;
    }

    /** 通过 MediaStore 写进 下载/MediaDownloader（Android 10 起不需要存储权限） */
    private String publish(File source, String name, String mime) throws IOException {
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        values.put(MediaStore.MediaColumns.MIME_TYPE, mime == null || mime.isEmpty() ? "video/mp4" : mime);
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + SUB_DIR);
        values.put(MediaStore.MediaColumns.IS_PENDING, 1);
        Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (uri == null) throw new IOException("MediaStore refused the new file");
        try {
            try (InputStream in = new FileInputStream(source);
                 OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IOException("cannot open " + uri);
                byte[] buffer = new byte[1 << 16];
                for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
            }
            // 同名时系统会自动改成“xxx (1).mp4”，把真正的名字读出来告诉用户
            try (Cursor c = getContentResolver().query(uri,
                    new String[]{MediaStore.MediaColumns.DISPLAY_NAME}, null, null, null)) {
                if (c != null && c.moveToFirst()) name = c.getString(0);
            }
        } catch (IOException e) {
            getContentResolver().delete(uri, null, null);
            throw e;
        }
        values.clear();
        values.put(MediaStore.MediaColumns.IS_PENDING, 0);
        getContentResolver().update(uri, values, null, null);
        return Environment.DIRECTORY_DOWNLOADS + "/" + SUB_DIR + "/" + name;
    }

    /**
     * 单文件直链由应用自己下载，不交给系统下载器：
     * 系统下载器要求网络处于“已验证可上网”状态，在没通过验证的网络上（比如连不上验证服务器）会一直等待。
     */
    private void downloadUrl(String url, String name) {
        toast(getString(R.string.download_started, name));
        new Thread(() -> {
            File part = null;
            try {
                File dir = new File(getCacheDir(), "parts");
                if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("cannot create " + dir);
                part = new File(dir, System.currentTimeMillis() + ".part");
                HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(20000);
                conn.setReadTimeout(20000);
                conn.setRequestProperty("Referer", HOME); // B 站的部分 CDN 节点会检查来源
                conn.setRequestProperty("User-Agent", USER_AGENT);
                if (conn.getResponseCode() / 100 != 2) throw new IOException("HTTP " + conn.getResponseCode());
                try (InputStream in = conn.getInputStream(); FileOutputStream out = new FileOutputStream(part)) {
                    byte[] buffer = new byte[1 << 16];
                    for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
                }
                String mime = conn.getContentType();
                String where = publish(part, name, mime == null ? null : mime.split(";")[0].trim());
                toast(where != null ? getString(R.string.saved_to, where) : getString(R.string.save_failed, name));
            } catch (Exception e) {
                Log.e(TAG, "download failed", e);
                toast(getString(R.string.save_failed, e.getMessage()));
            } finally {
                if (part != null) part.delete();
            }
        }, "single-file-download").start();
    }

    private static String safeName(String name) {
        String cleaned = name == null ? "" : name.replaceAll("[\\\\/:*?\"<>|\\u0000-\\u001f]", " ").trim();
        if (cleaned.isEmpty()) cleaned = "bilibili.mp4";
        return cleaned.length() > 120 ? cleaned.substring(0, 120) : cleaned;
    }

    private String readAsset(String name) {
        try (InputStream in = getAssets().open(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[1 << 16];
            for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            Log.e(TAG, "cannot read asset " + name, e);
            return "";
        }
    }

    private boolean isAppDebuggable() {
        return (getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0;
    }

    private void toast(String text) {
        runOnUiThread(() -> Toast.makeText(this, text, Toast.LENGTH_LONG).show());
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        discardPart();
        web.destroy();
        super.onDestroy();
    }
}
