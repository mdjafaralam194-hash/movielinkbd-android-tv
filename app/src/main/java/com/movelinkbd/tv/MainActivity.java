package com.movelinkbd.tv;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.webkit.*;
import android.view.KeyEvent;
import android.view.View;
import android.graphics.Bitmap;
import android.net.http.SslError;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {
    private WebView web;
    private final Set<String> blockedHosts = new HashSet<>();

    private void loadBlocklist() {
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(getAssets().open("adblock_domains.txt")));
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim().toLowerCase(Locale.US);
                if (!line.isEmpty() && !line.startsWith("#")) blockedHosts.add(line);
            }
            r.close();
        } catch (Exception ignored) {}
    }

    private boolean isBlocked(String url) {
        try {
            String host = new URI(url).getHost();
            if (host == null) return false;
            host = host.toLowerCase(Locale.US);
            for (String domain : blockedHosts) {
                if (host.equals(domain) || host.endsWith("." + domain)) return true;
            }
        } catch (Exception ignored) {}
        String u = url.toLowerCase(Locale.US);
        return u.contains("/popunder") || u.contains("clickunder") ||
               u.contains("adserver") || u.contains("doubleclick.net");
    }

    private WebResourceResponse emptyResponse() {
        return new WebResourceResponse("text/plain", "UTF-8",
                new java.io.ByteArrayInputStream(new byte[0]));
    }

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
                View.SYSTEM_UI_FLAG_FULLSCREEN |
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION |
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        loadBlocklist();

        web = new WebView(this);
        web.setFocusable(true);
        web.setFocusableInTouchMode(true);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadsImagesAutomatically(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(false);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(false);
        if (Build.VERSION.SDK_INT >= 21) s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url == null || isBlocked(url)) return true;
                if (url.startsWith("https://") || url.startsWith("http://")) return false;
                return true;
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, String url) {
                if (url != null && isBlocked(url)) return emptyResponse();
                return super.shouldInterceptRequest(view, url);
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (isBlocked(url)) return emptyResponse();
                return super.shouldInterceptRequest(view, request);
            }
            @Override public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                handler.cancel();
            }
            @Override public void onPageStarted(WebView view, String url, Bitmap icon) {
                if (url != null && isBlocked(url)) view.loadUrl("file:///android_asset/home.html");
                super.onPageStarted(view, url, icon);
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onCreateWindow(WebView view, boolean dialog, boolean userGesture, android.os.Message resultMsg) {
                return false;
            }
            @Override public void onPermissionRequest(PermissionRequest request) {
                request.deny();
            }
        });
        setContentView(web);
        web.loadUrl("file:///android_asset/home.html");
        web.requestFocus(View.FOCUS_DOWN);
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (web != null && web.canGoBack()) web.goBack();
            else if (web != null) web.loadUrl("file:///android_asset/home.html");
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_HOME) return super.onKeyDown(keyCode, event);
        return super.onKeyDown(keyCode, event);
    }

    @Override protected void onDestroy() {
        if (web != null) { web.stopLoading(); web.destroy(); web = null; }
        super.onDestroy();
    }
}