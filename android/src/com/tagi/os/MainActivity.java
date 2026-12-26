package com.tagi.os;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

public class MainActivity extends Activity {
    private WebView web;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.loadUrl("file:///android_asset/os.html");
        setContentView(web);
    }

    class Bridge {
        @JavascriptInterface
        public void browser() {
            startActivity(new Intent(MainActivity.this, BrowserActivity.class));
        }
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("back()", r -> { if (!"true".equals(r)) finish(); });
    }
}
