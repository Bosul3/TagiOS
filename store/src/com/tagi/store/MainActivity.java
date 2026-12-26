package com.tagi.store;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.webkit.*;
import android.widget.Toast;
import java.io.InputStream;
import java.util.Scanner;

public class MainActivity extends Activity {
    private WebView web;
    private long download = -1;

    private final BroadcastReceiver done = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            if (i.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -2) != download) return;
            Uri apk = ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).getUriForDownloadedFile(download);
            if (apk == null) { say("Descărcarea nu a reușit."); return; }
            startActivity(new Intent(Intent.ACTION_VIEW)
                    .setDataAndType(apk, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK));
        }
    };

    private void say(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        IntentFilter f = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(done, f, Context.RECEIVER_EXPORTED);
        else registerReceiver(done, f);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
        });
        web.addJavascriptInterface(new Bridge(), "Android");
        web.loadUrl("file:///android_asset/store.html");
        setContentView(web);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) web.evaluateJavascript("if(window.draw)draw()", null);
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(done);
        super.onDestroy();
    }

    class Bridge {
        @JavascriptInterface
        public boolean installed(String pkg) {
            return getPackageManager().getLaunchIntentForPackage(pkg) != null;
        }

        @JavascriptInterface
        public void open(String pkg) {
            Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
            if (i != null) startActivity(i);
        }

        @JavascriptInterface
        public void play(String pkg) {
            runOnUiThread(() -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://play.google.com/store/apps/details?id=" + Uri.encode(pkg))));
                } catch (ActivityNotFoundException e) { say("Nu pot deschide Google Play."); }
            });
        }

        @JavascriptInterface
        public void install(String name, String url) {
            runOnUiThread(() -> {
                if (!url.startsWith("https://github.com/")) { say("Sursă nepermisă."); return; }
                if (!getPackageManager().canRequestPackageInstalls()) {
                    say("Permite instalarea din Tagi Store, apoi apasă din nou.");
                    startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:" + getPackageName())));
                    return;
                }
                DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url))
                        .setTitle(name)
                        .setMimeType("application/vnd.android.package-archive")
                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        .setDestinationInExternalFilesDir(MainActivity.this, null, System.currentTimeMillis() + ".apk");
                download = ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(r);
                say("Se descarcă " + name + "...");
            });
        }

        @JavascriptInterface
        public String localCatalog() {
            try (InputStream in = getAssets().open("apps.json"); Scanner s = new Scanner(in, "UTF-8")) {
                return s.useDelimiter("\\A").next();
            } catch (Exception e) { return "[]"; }
        }
    }
}
