package com.tagi.os;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.IOException;

/** Tagi Browser: pagina de start din aplicatie, restul de pe internet. */
public class BrowserActivity extends Activity {
    private WebView web;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("tagi.home".equals(u.getHost()) && "/search".equals(u.getPath())) {
                    String q = u.getQueryParameter("q");
                    v.loadUrl("https://duckduckgo.com/?q=" + Uri.encode(q == null ? "" : q));
                    return true;
                }
                String s = u.getScheme();
                return !("https".equals(s) || "http".equals(s));
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (!"tagi.home".equals(u.getHost())) return null;
                boolean logo = "/logo.png".equals(u.getPath());
                try {
                    return new WebResourceResponse(logo ? "image/png" : "text/html", "utf-8",
                            getAssets().open(logo ? "logo.png" : "home.html"));
                } catch (IOException e) {
                    return null;
                }
            }
        });
        web.loadUrl("https://tagi.home/");
        setContentView(web);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else finish();
    }
}
