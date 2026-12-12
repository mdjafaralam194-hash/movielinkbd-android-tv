package com.movelinkbd.tv;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.webkit.*;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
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
        try {
            URI parsed = new URI(url);
            String path = parsed.getPath() == null ? "" : parsed.getPath().toLowerCase(Locale.US);
            // Block common ad-delivery and pop-under URL paths without blocking generic words like "ads".
            String[] adPaths = {"/adserver", "/adservice", "/popunder", "/clickunder", "/popup", "/advertisement", "/bannerad"};
            for (String marker : adPaths) if (path.contains(marker)) return true;
            return false;
        } catch (Exception ignored) {
            return u.contains("/popunder/") || u.contains("/clickunder/") || u.contains("/adserver/");
        }
    }

    private WebResourceResponse emptyResponse() {
        return new WebResourceResponse("text/plain", "UTF-8",
                new java.io.ByteArrayInputStream(new byte[0]));
    }

    private void injectTvNavigation(WebView view) {
        String script = "(function(){try{" +
            "if(window.__mlbdTvKeys)return;window.__mlbdTvKeys=true;" +
            // Stop script-created popups and new-tab ad redirects.
            "try{window.open=function(){return null;};}catch(e){}" +
            "document.addEventListener('click',function(e){var a=e.target&&e.target.closest?e.target.closest('a'):null;if(a){var href=(a.href||'').toLowerCase(),txt=(a.innerText||a.textContent||'').toLowerCase();if(a.target==='_blank'||/download|\\.zip|\\.apk|\\.exe/.test(txt+' '+href)){if(a.target==='_blank'){e.preventDefault();e.stopImmediatePropagation();return;}}}},true);" +
            // Hide episode download links/buttons while leaving play/watch controls available.
            "function hideDownloads(){var els=document.querySelectorAll('a,button,[role=button]');els.forEach(function(el){if(el.dataset.mlbdDlChecked)return;var t=(el.innerText||el.textContent||'').trim().toLowerCase(),h=(el.getAttribute('href')||'').toLowerCase(),v=(el.getAttribute('title')||'').toLowerCase();if(/download|\\b480p\\b|\\b720p\\b|\\b1080p\\b|\\b2160p\\b/.test(t+' '+v)||/download/.test(h)){el.dataset.mlbdDlChecked='1';el.style.setProperty('display','none','important');el.setAttribute('aria-hidden','true');}});}" +
            "hideDownloads();" +
            "var dlObs=new MutationObserver(function(){hideDownloads();});" +
            "if(document.documentElement)dlObs.observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['href','title']});" +
            "var css=':focus{outline:4px solid #62ffe0!important;outline-offset:3px!important;box-shadow:0 0 18px #31d9bd66!important}button,a,input,select,textarea,[role=button],[tabindex]{scroll-margin:28px}'+" +
            " 'button,a,input,select,textarea,[role=button]{min-height:38px}' ;" +
            "var st=document.createElement('style');st.textContent=css;document.head&&document.head.appendChild(st);" +
            "function items(){return Array.prototype.slice.call(document.querySelectorAll('a[href],button,input:not([type=hidden]),select,textarea,[role=button],[tabindex]')).filter(function(e){var r=e.getBoundingClientRect(),s=getComputedStyle(e);return r.width>0&&r.height>0&&s.visibility!=='hidden'&&!e.disabled&&e.tabIndex>=0;});}" +
            "function move(k){var all=items(),cur=document.activeElement;if(!cur||all.indexOf(cur)<0){if(all.length){all[0].focus();all[0].scrollIntoView({block:'nearest'});return true;}return false;}" +
            "var a=cur.getBoundingClientRect(),cx=a.left+a.width/2,cy=a.top+a.height/2,best=null,bs=1e20;" +
            "all.forEach(function(el){if(el===cur)return;var r=el.getBoundingClientRect(),dx=r.left+r.width/2-cx,dy=r.top+r.height/2-cy,p,q;" +
            "if(k==='ArrowRight'){if(dx<=4)return;p=dx;q=Math.abs(dy)}if(k==='ArrowLeft'){if(dx>=-4)return;p=-dx;q=Math.abs(dy)}" +
            "if(k==='ArrowDown'){if(dy<=4)return;p=dy;q=Math.abs(dx)}if(k==='ArrowUp'){if(dy>=-4)return;p=-dy;q=Math.abs(dx)}" +
            "var sc=p+q*1.7;if(sc<bs){bs=sc;best=el;}});" +
            "if(best){best.focus();best.scrollIntoView({block:'nearest',inline:'nearest'});return true;}return false;}" +
            "document.addEventListener('keydown',function(e){if(['ArrowUp','ArrowDown','ArrowLeft','ArrowRight'].indexOf(e.key)<0)return;" +
            "var t=e.target,tag=(t&&t.tagName||'').toLowerCase();if(tag==='video'||tag==='audio'||tag==='input'||tag==='textarea'||tag==='select'||(t&&t.isContentEditable))return;" +
            "if(move(e.key)){e.preventDefault();e.stopImmediatePropagation();}},true);" +
            "var mo=new MutationObserver(function(){items().forEach(function(e){if(e.tagName==='A'&& !e.hasAttribute('tabindex'))e.setAttribute('tabindex','0');});});" +
            "if(document.documentElement)mo.observe(document.documentElement,{childList:true,subtree:true});" +
            "items().forEach(function(e){if(e.tagName==='A'&&!e.hasAttribute('tabindex'))e.setAttribute('tabindex','0');});" +
            "}catch(e){}})();";
        if (Build.VERSION.SDK_INT >= 19) view.evaluateJavascript(script, null);
        else view.loadUrl("javascript:" + script);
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
        web.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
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

        // Reduce third-party ad/tracker cookie profiling. Some embedded players may require third-party cookies.
        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(web, false);


        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url == null || isBlocked(url)) return true;
                return !(url.startsWith("https://") || url.startsWith("http://"));
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url == null || isBlocked(url)) return true;
                return !(url.startsWith("https://") || url.startsWith("http://"));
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
            @Override public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) { handler.cancel(); }
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                injectTvNavigation(view);
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onCreateWindow(WebView view, boolean dialog, boolean userGesture, android.os.Message resultMsg) { return false; }
            @Override public void onPermissionRequest(PermissionRequest request) { request.deny(); }
        });
        setContentView(web);
        web.loadUrl("file:///android_asset/home.html");
        web.requestFocus(View.FOCUS_DOWN);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (web != null) {
                if (web.canGoBack()) web.goBack();
                else web.loadUrl("file:///android_asset/home.html");
            }
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override protected void onDestroy() {
        if (web != null) { web.stopLoading(); web.destroy(); web = null; }
        super.onDestroy();
    }
}