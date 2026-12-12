package ai.learnharness.android;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.*;

public class MainActivity extends Activity {
    private WebView web;
    private TextView status;
    private FrameLayout root;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ValueCallback<Uri[]> fileCallback;
    private WebMessagePort exportPort;
    private PermissionRequest audioRequest;
    private String exportPath;
    private int exportPickerRequest;
    private boolean pageFailed;
    private static final int MAX_EXPORT = 25 * 1024 * 1024;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) {
            exportPath = state.getString("exportPath");
            exportPickerRequest = state.getInt("exportPickerRequest");
        }
        pruneStagedExports();
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(20, 20, 20));
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        setContentView(root);
        status = new TextView(this);
        status.setText(R.string.starting);
        status.setTextColor(Color.rgb(230, 230, 230));
        status.setGravity(Gravity.CENTER);
        status.setPadding(32, 32, 32, 32);
        root.addView(status, new FrameLayout.LayoutParams(-1, -1));
        if (Build.VERSION.SDK_INT >= 33) Api33.register(this);
    }

    private static class Api33 {
        static void register(MainActivity activity) {
            if (Build.VERSION.SDK_INT < 33) return;
            activity.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, activity::handleBack);
        }
    }

    // Only the API 31–32 fallback. API 33+ gestures use the dispatcher registered in onCreate.
    @android.annotation.SuppressLint("GestureBackNavigation")
    @Override public void onBackPressed() {
        if (Build.VERSION.SDK_INT < 33) handleBack();
        else super.onBackPressed();
    }

    private void handleBack() {
        WebView current = web;
        if (current == null) { moveTaskToBack(true); return; }
        current.evaluateJavascript("(() => { const layers = [...document.querySelectorAll('[data-lh-menu], [role=dialog], [role=menu], [data-testid=chain-table-overlay]')].filter(e=>e.getBoundingClientRect().width>0); const layer = layers[layers.length-1]; if(layer) { layer.dispatchEvent(new KeyboardEvent('keydown',{key:'Escape',bubbles:true,cancelable:true})); return true; } const sidebar = document.querySelector('.lh-sidebar'); if(sidebar?.getAttribute('aria-hidden') === 'false') { sidebar.querySelector('[aria-label=\"Close sidebar\"]')?.click(); return true; } return false; })()", consumed -> {
            if (web != current || isFinishing() || isDestroyed() || "true".equals(consumed)) return;
            if (current.canGoBack()) current.goBack();
            else moveTaskToBack(true);
        });
    }

    private boolean resumed;
    private final Runnable poll = this::awaitRuntime;
    private long startDeadline;
    private String activeToken;

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        RuntimeService.cancelIdleStop();
        if (web != null && !pageFailed && RuntimeService.ready && RuntimeService.token != null
                && RuntimeService.token.equals(activeToken)) {
            handler.post(poll);
        } else {
            startWhenVisible();
        }
    }

    @Override protected void onPause() {
        resumed = false;
        handler.removeCallbacks(poll);
        super.onPause();
    }

    @Override protected void onStop() {
        super.onStop();
        RuntimeService.requestIdleStop();
    }

    private void startWhenVisible() {
        if (!resumed || isFinishing() || isDestroyed()) return;
        handler.removeCallbacks(poll);
        releaseWebView();
        status.setOnClickListener(null);
        status.setText(R.string.unpacking);
        status.setVisibility(View.VISIBLE);
        startDeadline = SystemClock.elapsedRealtime() + 180_000;
        try {
            if (!RuntimeService.ready) startForegroundService(new Intent(this, RuntimeService.class));
            handler.postDelayed(poll, 400);
        } catch (IllegalStateException | SecurityException error) {
            showFailure("系统未允许启动前台服务。请在应用前台重试。");
        }
    }

    private void showFailure(String detail) {
        handler.removeCallbacks(poll);
        status.setText(getString(R.string.interrupted, detail));
        status.setVisibility(View.VISIBLE);
        status.setOnClickListener(v -> startWhenVisible());
    }

    private void awaitRuntime() {
        if (!resumed || isFinishing() || isDestroyed()) return;
        if (RuntimeService.failure != null) {
            showFailure(RuntimeService.failure);
        } else if (RuntimeService.ready && RuntimeService.token != null) {
            if (web == null) {
                activeToken = RuntimeService.token;
                try { openApp(); }
                catch (RuntimeException error) {
                    releaseWebView();
                    showFailure("系统 WebView 初始化失败 (" + error.getClass().getSimpleName() + ")");
                    return;
                }
            }
            handler.postDelayed(poll, 3000);
        } else if (web != null || SystemClock.elapsedRealtime() >= startDeadline) {
            showFailure("本地服务已停止或启动超时。");
        } else handler.postDelayed(poll, 250);
    }

    private boolean local(Uri uri) {
        return RuntimeService.origin != null && "http".equals(uri.getScheme()) && "127.0.0.1".equals(uri.getHost())
            && uri.getPort() == Uri.parse(RuntimeService.origin).getPort();
    }

    private void external(Uri uri) {
        if (!"https".equals(uri.getScheme()) && !"mailto".equals(uri.getScheme())) return;
        try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); }
        catch (ActivityNotFoundException error) { Toast.makeText(this, "No app can open this link", Toast.LENGTH_LONG).show(); }
    }

    @SuppressWarnings("SetJavaScriptEnabled")
    private void openApp() {
        pageFailed = false;
        web = new WebView(this);
        android.content.pm.PackageInfo engine = WebView.getCurrentWebViewPackage();
        status.setText(getString(R.string.loading_page, engine == null ? "未知" : engine.versionName));
        web.setBackgroundColor(Color.rgb(20, 20, 20));
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setSupportMultipleWindows(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setUserAgentString(settings.getUserAgentString() + " LearnHarnessAndroid");
        WebView.setWebContentsDebuggingEnabled((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setCookie(RuntimeService.origin, "lh_android=" + RuntimeService.token + "; Path=/; HttpOnly; SameSite=Strict");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (!request.isForMainFrame()) return false;
                if (local(request.getUrl())) return false;
                external(request.getUrl());
                return true;
            }
            @Override public void onPageFinished(WebView view, String url) {
                if (view != web || pageFailed || !local(Uri.parse(url))) return;
                status.setVisibility(View.GONE);
                // The message port is delivered only to the app's main frame, never demo iframes.
                if (exportPort != null) exportPort.close();
                WebMessagePort[] ports = view.createWebMessageChannel();
                exportPort = ports[0];
                ports[0].setWebMessageCallback(new WebMessagePort.WebMessageCallback() {
                    @Override public void onMessage(WebMessagePort port, WebMessage message) {
                        try {
                            if (message.getData() == null || message.getData().length() > MAX_EXPORT) return;
                            JSONObject payload = new JSONObject(message.getData());
                            saveDocument(payload.getString("name"), payload.getString("mime"), payload.getString("text").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                        } catch (JSONException error) { Toast.makeText(MainActivity.this, "Cannot export this file", Toast.LENGTH_LONG).show(); }
                    }
                });
                String nonce = java.util.UUID.randomUUID().toString();
                view.evaluateJavascript("window.addEventListener('message', function receive(e) { if(e.data !== " + JSONObject.quote(nonce) + " || !e.ports[0]) return; window.removeEventListener('message', receive); const port=e.ports[0]; window.lhAndroidSaveText=(name,text,mime)=>port.postMessage(JSON.stringify({name,text,mime})); });", ignored ->
                    view.postWebMessage(new WebMessage(nonce, new WebMessagePort[]{ports[1]}), Uri.parse(RuntimeService.origin)));
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (view != web || !request.isForMainFrame()) return;
                pageFailed = true;
                showFailure("本地页面加载失败 (WebView " + error.getErrorCode() + ")");
            }
            @Override public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                if (isFinishing() || isDestroyed()) return true;
                if (view == web) {
                    releaseWebView();
                    startWhenVisible();
                }
                return true;
            }
        });
        web.setDownloadListener((url, userAgent, disposition, mime, length) -> {
            if (!local(Uri.parse(url))) return;
            new Thread(() -> {
                HttpURLConnection connection = null;
                try {
                    connection = (HttpURLConnection) new URL(url).openConnection();
                    connection.setRequestProperty("Cookie", CookieManager.getInstance().getCookie(RuntimeService.origin));
                    connection.setInstanceFollowRedirects(false);
                    connection.setConnectTimeout(10000);
                    connection.setReadTimeout(30000);
                    if (connection.getResponseCode() != 200 || connection.getContentLengthLong() > MAX_EXPORT) throw new IOException("Cannot download this file");
                    byte[] bytes;
                    try (InputStream input = connection.getInputStream()) { bytes = StreamIO.readLimited(input, MAX_EXPORT); }
                    String name = URLUtil.guessFileName(url, disposition, mime);
                    runOnUiThread(() -> saveDocument(name, mime, bytes));
                } catch (IOException error) { runOnUiThread(() -> Toast.makeText(this, "Export failed. Try again.", Toast.LENGTH_LONG).show()); }
                finally { if (connection != null) connection.disconnect(); }
            }, "learnharness-export").start();
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
                intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, params.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE);
                try { startActivityForResult(intent, 1); } catch (ActivityNotFoundException error) { fileCallback.onReceiveValue(null); fileCallback = null; }
                return true;
            }
            @Override public void onPermissionRequest(PermissionRequest request) {
                if (!local(request.getOrigin()) || !java.util.Arrays.equals(request.getResources(), new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE})) { request.deny(); return; }
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) request.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});
                else { audioRequest = request; requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 2); }
            }
            @Override public void onPermissionRequestCanceled(PermissionRequest request) { if (audioRequest == request) audioRequest = null; }
            @Override public boolean onCreateWindow(WebView view, boolean dialog, boolean gesture, Message result) {
                if (!gesture) return false;
                WebView popup = new WebView(MainActivity.this);
                popup.setWebViewClient(new WebViewClient() {
                    @Override public boolean shouldOverrideUrlLoading(WebView child, WebResourceRequest request) {
                        if (local(request.getUrl()) || "about".equals(request.getUrl().getScheme())) return false;
                        external(request.getUrl());
                        handler.post(child::destroy);
                        return true;
                    }
                });
                ((WebView.WebViewTransport) result.obj).setWebView(popup);
                result.sendToTarget();
                return true;
            }
        });
        root.addView(web, 0, new FrameLayout.LayoutParams(-1, -1));
        web.loadUrl(RuntimeService.origin);
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(code, permissions, grants);
        if (code == 2 && audioRequest != null) {
            if (grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) audioRequest.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});
            else audioRequest.deny();
            audioRequest = null;
        }
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code == 1 && fileCallback != null) { fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data)); fileCallback = null; }
        if (code == exportPickerRequest && code == 3) {
            File staged = exportPath == null ? null : new File(exportPath);
            exportPath = null;
            exportPickerRequest = 0;
            if (result == RESULT_OK && data != null && data.getData() != null && staged != null && staged.isFile()) {
                Uri destination = data.getData();
                new Thread(() -> {
                    try (InputStream input = new FileInputStream(staged); OutputStream output = getContentResolver().openOutputStream(destination, "wt")) {
                        if (output == null) throw new IOException("No destination");
                        StreamIO.copy(input, output, new byte[16384]);
                        runOnUiThread(() -> Toast.makeText(this, "File saved", Toast.LENGTH_SHORT).show());
                    } catch (IOException error) { runOnUiThread(() -> Toast.makeText(this, "Could not save the file. Try exporting again.", Toast.LENGTH_LONG).show()); }
                    finally { staged.delete(); }
                }, "learnharness-save").start();
            } else if (staged != null) staged.delete();
        }
    }

    private void saveDocument(String name, String mime, byte[] bytes) {
        if (isFinishing() || isDestroyed() || exportPath != null) return;
        if (bytes.length > MAX_EXPORT) { Toast.makeText(this, "Exports are limited to 25 MB", Toast.LENGTH_LONG).show(); return; }
        File staged;
        try {
            staged = File.createTempFile("learnharness-export-", ".tmp", getCacheDir());
            try (OutputStream output = new FileOutputStream(staged)) { output.write(bytes); }
        } catch (IOException error) { Toast.makeText(this, "Could not prepare the export. Check free storage and try again.", Toast.LENGTH_LONG).show(); return; }
        exportPath = staged.getAbsolutePath();
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType(mime == null || !mime.contains("/") ? "application/octet-stream" : mime)
            .putExtra(Intent.EXTRA_TITLE, name.replaceAll("[/\\\\\\p{Cntrl}]", "_").substring(0, Math.min(128, name.length())));
        exportPickerRequest = 3;
        try { startActivityForResult(intent, 3); }
        catch (ActivityNotFoundException error) { staged.delete(); exportPath = null; exportPickerRequest = 0; Toast.makeText(this, "No document app is installed", Toast.LENGTH_LONG).show(); }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("exportPath", exportPath);
        state.putInt("exportPickerRequest", exportPickerRequest);
        super.onSaveInstanceState(state);
    }

    private void releaseWebView() {
        if (fileCallback != null) { fileCallback.onReceiveValue(null); fileCallback = null; }
        if (audioRequest != null) { audioRequest.deny(); audioRequest = null; }
        if (exportPort != null) { exportPort.close(); exportPort = null; }
        if (web != null) { root.removeView(web); web.destroy(); web = null; }
        activeToken = null;
    }

    private void pruneStagedExports() {
        File[] files = getCacheDir().listFiles((dir, name) -> name.startsWith("learnharness-export-"));
        if (files == null) return;
        long cutoff = System.currentTimeMillis() - 24L * 60 * 60 * 1000;
        for (File file : files) if (!file.getAbsolutePath().equals(exportPath) && file.lastModified() < cutoff) file.delete();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        releaseWebView();
        super.onDestroy();
    }
}
