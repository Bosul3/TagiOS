package com.tagi.browser;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.net.Uri;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.json.*;

public class MainActivity extends Activity {
    static final String[][] PRESETS = {
        {"Buton „sus”", "var b=document.createElement('button');b.textContent='↑';b.style.cssText='position:fixed;right:16px;bottom:20px;z-index:999999;width:46px;height:46px;border-radius:50%;border:0;background:#ff9e6b;font-size:22px';b.onclick=function(){scrollTo({top:0,behavior:'smooth'})};document.body.appendChild(b);"},
        {"Video la viteza 1.5x", "setInterval(function(){document.querySelectorAll('video').forEach(function(v){v.playbackRate=1.5})},1000);"},
        {"Text mai mare", "document.body.style.zoom='1.15';"},
        {"Ascunde bannerele cookie", "var s=document.createElement('style');s.textContent='#onetrust-consent-sdk,#CybotCookiebotDialog,.cc-window,.cookie-banner,#cookie-banner,.qc-cmp2-container{display:none!important}html,body{overflow:auto!important}';document.head.appendChild(s);"},
        {"Permite copierea textului", "var s=document.createElement('style');s.textContent='*{user-select:text!important;-webkit-user-select:text!important}';document.head.appendChild(s);['copy','contextmenu','selectstart'].forEach(function(e){document.addEventListener(e,function(x){x.stopPropagation()},true)});"}
    };
    static final String[] ENGINES = {"DuckDuckGo", "Google", "Bing", "Brave Search", "Tagi Search"};
    static final String[] ENGINE_URLS = {"https://duckduckgo.com/", "https://www.google.com/search", "https://www.bing.com/search", "https://search.brave.com/search", "https://tagi.home/search"};
    static final String HOME = "https://tagi.home/";
    static final int BG = 0xFF1C2440, BAR = 0xFF2E2748, FG = 0xFFF2F4F8, ACCENT = 0xFFFF9E6B;

    final List<WebView> tabs = new ArrayList<WebView>();
    int current = 0;
    FrameLayout holder, root;
    EditText address;
    TextView tabsButton;
    ProgressBar progress;
    SharedPreferences prefs;
    final Set<String> blocked = new HashSet<String>();
    volatile boolean adblock = true;
    volatile int blockedCount = 0;
    String defaultAgent;
    View fullscreen;
    View topBar;
    Dialog lock;
    boolean unlocked, pickingFile;
    String youtubeScript;
    WebChromeClient.CustomViewCallback fullscreenCallback;
    ValueCallback<Uri[]> fileCallback;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("tagi", MODE_PRIVATE);
        adblock = prefs.getBoolean("adblock", true);
        loadBlocklist();
        if (!prefs.getBoolean("tagiSearch", false)) prefs.edit().putInt("engine", 4).putBoolean("tagiSearch", true).apply();
        buildUi();
        secure();
        Uri data = getIntent().getData();
        newTab(data != null && isWeb(data) ? data.toString() : HOME);
    }

    @Override protected void onNewIntent(Intent i) {
        Uri d = i.getData();
        if (d != null && isWeb(d)) newTab(d.toString());
    }

    boolean isWeb(Uri u) { return "http".equals(u.getScheme()) || "https".equals(u.getScheme()); }

    void loadBlocklist() {
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(getAssets().open("blocklist.txt")));
            String line;
            while ((line = r.readLine()) != null) if (line.trim().length() > 0) blocked.add(line.trim());
            r.close();
        } catch (IOException e) { Toast.makeText(this, "Lista de reclame lipsește", Toast.LENGTH_LONG).show(); }
    }

    boolean isAd(String host) {
        if (host == null) return false;
        host = host.toLowerCase(Locale.ROOT);
        while (true) {
            if (blocked.contains(host)) return true;
            int dot = host.indexOf('.');
            if (dot < 0) return false;
            host = host.substring(dot + 1);
        }
    }

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + .5f); }

    TextView button(String text, View.OnClickListener l) {
        TextView t = new TextView(this);
        t.setText(text); t.setTextColor(FG); t.setTextSize(20); t.setGravity(Gravity.CENTER);
        t.setOnClickListener(l); t.setMinWidth(dp(44)); t.setMinHeight(dp(48));
        return t;
    }

    GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(radius)); return g;
    }

    int themeRes(int attr) {
        TypedValue v = new TypedValue(); getTheme().resolveAttribute(attr, v, true); return v.resourceId;
    }

    ImageView icon(int res, View.OnClickListener l) {
        ImageView i = new ImageView(this);
        i.setImageResource(res); i.setScaleType(ImageView.ScaleType.CENTER); i.setOnClickListener(l);
        i.setBackgroundResource(themeRes(android.R.attr.selectableItemBackgroundBorderless));
        return i;
    }

    void buildUi() {
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        root = new FrameLayout(this);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setBackgroundColor(BG);

        LinearLayout top = new LinearLayout(this);
        top.setPadding(dp(10), dp(8), dp(6), dp(6)); top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout pill = new LinearLayout(this);
        pill.setBackground(round(BAR, 24)); pill.setGravity(Gravity.CENTER_VERTICAL); pill.setPadding(dp(6), 0, dp(6), 0);
        ImageView shield = icon(R.drawable.ic_shield, new View.OnClickListener() { public void onClick(View v) {
            toast("Reclame și trackere blocate: " + blockedCount); } });
        shield.setColorFilter(ACCENT);
        address = new EditText(this);
        address.setBackground(null);
        address.setSingleLine(true); address.setTextColor(FG); address.setHintTextColor(0xFF8A93A3);
        address.setHint("Caută sau scrie o adresă"); address.setTextSize(15);
        address.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO); address.setSelectAllOnFocus(true);
        address.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int a, KeyEvent e) { go(address.getText().toString()); return true; } });
        pill.addView(shield, dp(36), dp(46));
        pill.addView(address, new LinearLayout.LayoutParams(0, dp(46), 1));
        pill.addView(icon(R.drawable.ic_reload, new View.OnClickListener() { public void onClick(View v) { web().reload(); } }), dp(40), dp(46));
        top.addView(pill, new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(icon(R.drawable.ic_more, new View.OnClickListener() { public void onClick(View v) { showMenu(); } }), dp(40), dp(46));
        column.addView(top);
        topBar = top;

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.getProgressDrawable().setColorFilter(ACCENT, android.graphics.PorterDuff.Mode.SRC_IN);
        column.addView(progress, new LinearLayout.LayoutParams(-1, dp(3)));

        holder = new FrameLayout(this);
        column.addView(holder, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setBackgroundColor(BAR);
        LinearLayout.LayoutParams each = new LinearLayout.LayoutParams(0, dp(56), 1);
        bottom.addView(icon(R.drawable.ic_back, new View.OnClickListener() { public void onClick(View v) { if (web().canGoBack()) web().goBack(); } }), each);
        bottom.addView(icon(R.drawable.ic_fwd, new View.OnClickListener() { public void onClick(View v) { if (web().canGoForward()) web().goForward(); } }), each);
        bottom.addView(icon(R.drawable.ic_home, new View.OnClickListener() { public void onClick(View v) { home(web()); } }), each);
        FrameLayout box = new FrameLayout(this);
        box.addView(icon(R.drawable.ic_tabs, new View.OnClickListener() { public void onClick(View v) { showTabs(); } }), -1, -1);
        tabsButton = new TextView(this); tabsButton.setTextColor(FG); tabsButton.setTextSize(11); tabsButton.setGravity(Gravity.CENTER);
        box.addView(tabsButton, -1, -1);
        bottom.addView(box, each);
        bottom.addView(icon(R.drawable.ic_ext, new View.OnClickListener() { public void onClick(View v) { showExtensions(); } }), each);
        column.addView(bottom);

        root.addView(column);
        root.setFitsSystemWindows(true);
        setContentView(root);
    }

    WebView web() { return tabs.get(current); }
    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    void home(WebView w) { w.loadUrl(HOME); }

    void go(String input) {
        String s = input.trim();
        if (s.length() == 0) return;
        String url;
        if (s.startsWith("http://") || s.startsWith("https://")) url = s;
        else if (s.indexOf(' ') < 0 && s.indexOf('.') > 0) url = "https://" + s;
        else url = ENGINE_URLS[engine()] + "?q=" + Uri.encode(s);
        web().loadUrl(url);
        address.clearFocus();
        ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(), 0);
        web().requestFocus();
    }

    void applySettings(WebView w) {
        WebSettings s = w.getSettings();
        boolean desktop = prefs.getBoolean("desktop", false);
        s.setUserAgentString(desktop ? "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Safari/537.36" : defaultAgent);
        s.setBlockNetworkImage(prefs.getBoolean("noimages", false));
    }

    void newTab(String url) {
        final WebView w = new WebView(this);
        WebSettings s = w.getSettings();
        if (defaultAgent == null) defaultAgent = s.getUserAgentString();
        s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setDatabaseEnabled(true);
        s.setUseWideViewPort(true); s.setLoadWithOverviewMode(true);
        s.setBuiltInZoomControls(true); s.setDisplayZoomControls(false);
        s.setAllowFileAccess(false); s.setAllowContentAccess(false);
        applySettings(w);

        w.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                if ("tagi.home".equals(r.getUrl().getHost())) {
                    if ("/web".equals(r.getUrl().getPath())) return webResults(r.getUrl().getQueryParameter("q"), r.getUrl().getQueryParameter("next"));
                    try {
                        if ("/logo.png".equals(r.getUrl().getPath())) return new WebResourceResponse("image/png", null, getAssets().open("logo.png")); Scanner sc = new Scanner(getAssets().open("/search".equals(r.getUrl().getPath()) ? "search.html" : "home.html"), "UTF-8").useDelimiter("\\A");
                        String html = sc.next().replace("https://duckduckgo.com/", ENGINE_URLS[engine()])
                            .replace("__CLEARED__", String.valueOf(prefs.getLong("clearedAt", 0)))
                            .replace("Caută pe web", "Caută cu " + ENGINES[engine()]);
                        sc.close();
                        return new WebResourceResponse("text/html", "utf-8", new ByteArrayInputStream(html.getBytes("UTF-8"))); }
                    catch (IOException e) { return null; }
                }
                if (adblock && !r.isForMainFrame() && isAd(r.getUrl().getHost())) {
                    blockedCount++;
                    return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
                }
                return null;
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
                if (url.equals(HOME + "menu")) {
                    if (v.getUrl() != null && (v.getUrl().startsWith(HOME) || tagiWeb(v.getUrl()))) showMenu();
                    return true;
                }
                Uri u = Uri.parse(url);
                if (isWeb(u)) return false;
                String sch = u.getScheme();
                if ("tel".equals(sch) || "mailto".equals(sch) || "sms".equals(sch) || "geo".equals(sch) || "market".equals(sch)) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (ActivityNotFoundException e) { toast("Nicio aplicație pentru acest link"); }
                }
                return true;
            }
            @Override public void onPageStarted(WebView v, String url, Bitmap icon) { showUrl(v, url); youtube(v, url); }
            @Override public void onPageFinished(WebView v, String url) {
                showUrl(v, url);
                inject(v, url);
                if (!url.startsWith(HOME) && isWeb(Uri.parse(url))) remember("history", v.getTitle(), url, 100);
            }
        });
        w.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView v, int p) {
                if (v == web()) { progress.setProgress(p); progress.setVisibility(p == 100 ? View.INVISIBLE : View.VISIBLE); }
            }
            @Override public void onShowCustomView(View v, CustomViewCallback cb) {
                if (fullscreen != null) { cb.onCustomViewHidden(); return; }
                fullscreen = v; fullscreenCallback = cb; v.setBackgroundColor(Color.BLACK);
                root.addView(v, new FrameLayout.LayoutParams(-1, -1));
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            }
            @Override public void onHideCustomView() { exitFullscreen(); }
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = cb;
                try { pickingFile = true; startActivityForResult(p.createIntent(), 1); }
                catch (ActivityNotFoundException e) { fileCallback = null; pickingFile = false; return false; }
                return true;
            }
        });
        w.setDownloadListener(new DownloadListener() {
            public void onDownloadStart(String url, String agent, String disposition, String mime, long length) {
                download(url, agent, disposition, mime);
            }
        });
        tabs.add(w);
        switchTo(tabs.size() - 1);
        if (HOME.equals(url)) home(w); else w.loadUrl(url);
    }

    void download(final String url, final String agent, final String disposition, final String mime) {
        if (!isWeb(Uri.parse(url))) { toast("Acest tip de descărcare nu este suportat"); return; }
        if (Build.VERSION.SDK_INT < 29 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 2);
            toast("Permite accesul, apoi apasă din nou pe descărcare");
            return;
        }
        final String name = URLUtil.guessFileName(url, disposition, mime);
        new AlertDialog.Builder(this).setTitle("Descarci fișierul?").setMessage(name)
            .setPositiveButton("Descarcă", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int i) {
                DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
                r.addRequestHeader("User-Agent", agent);
                String cookie = CookieManager.getInstance().getCookie(url);
                if (cookie != null) r.addRequestHeader("Cookie", cookie);
                r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
                ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(r);
                showDownloads();
            }}).setNegativeButton("Anulează", null).show();
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        pickingFile = false;
        if (req == 1 && fileCallback != null) {
            fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            fileCallback = null;
        }
    }

    void showUrl(WebView v, String url) {
        if (v == web()) topBar.setVisibility(url.startsWith(HOME + "search") || tagiWeb(url) ? View.GONE : View.VISIBLE);
        if (v == web() && !address.hasFocus()) {
            String q = url.startsWith(HOME) || tagiWeb(url) ? Uri.parse(url).getQueryParameter("q") : null;
            address.setText(q != null ? q : url.startsWith(HOME) || url.startsWith("data:") ? "" : url);
        }
    }

    void inject(WebView v, String url) {
        if (url.startsWith(HOME)) return;
        youtube(v, url);
        if (tagiWeb(url)) { run(v, asset("skin.js")); return; }
        if (adblock) css(v, "ins.adsbygoogle,[id^='google_ads'],[id^='div-gpt-ad'],.ad-banner,.ad-container,.advertisement,.adsbox,.taboola,.OUTBRAIN{display:none!important}");
        if (prefs.getBoolean("dark", false)) css(v, "html{filter:invert(1) hue-rotate(180deg)!important;background:#fff!important}img,video,picture,canvas,iframe{filter:invert(1) hue-rotate(180deg)!important}");
        for (int i = 0; i < PRESETS.length; i++)
            if (prefs.getBoolean("preset" + i, false)) run(v, PRESETS[i][1]);
        JSONArray scripts = list("scripts");
        for (int i = 0; i < scripts.length(); i++) {
            JSONObject o = scripts.optJSONObject(i);
            if (o != null && o.optBoolean("on", true)) run(v, o.optString("code"));
        }
    }

    void youtube(WebView v, String url) {
        String host = Uri.parse(url).getHost();
        if (!adblock || host == null || !(host.equals("youtube.com") || host.endsWith(".youtube.com"))) return;
        if (youtubeScript == null) {
            try {
                InputStream in = getAssets().open("youtube.js");
                Scanner sc = new Scanner(in, "UTF-8").useDelimiter("\\A");
                youtubeScript = sc.next(); sc.close();
            } catch (IOException e) { return; }
        }
        v.evaluateJavascript(youtubeScript, null);
    }

    void run(WebView v, String code) {
        v.evaluateJavascript("(function(){try{\n" + code + "\n}catch(e){console.log(e)}})()", null);
    }

    boolean tagiWeb(String url) { return false; }

    /** Runs on the WebView's background thread. Returns the raw results page; search.html reads it. */
    WebResourceResponse webResults(String q, String next) {
        String body = "";
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(
                "https://html.duckduckgo.com/html/?kl=ro-ro&q=" + Uri.encode(q == null ? "" : q)).openConnection();
            c.setConnectTimeout(10000); c.setReadTimeout(10000);
            if (defaultAgent != null) c.setRequestProperty("User-Agent", defaultAgent);
            c.setRequestProperty("Accept-Language", "ro-RO,ro;q=0.9,en;q=0.8");
            if (next != null) {
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                java.io.OutputStream out = c.getOutputStream();
                out.write(next.getBytes("UTF-8")); out.close();
            }
            Scanner sc = new Scanner(c.getInputStream(), "UTF-8").useDelimiter("\\A");
            if (sc.hasNext()) body = sc.next();
            sc.close();
        } catch (IOException e) { body = ""; }
        try { return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(body.getBytes("UTF-8"))); }
        catch (IOException e) { return null; }
    }

    String asset(String name) {
        try {
            Scanner sc = new Scanner(getAssets().open(name), "UTF-8").useDelimiter("\\A");
            String text = sc.next(); sc.close();
            return text;
        } catch (IOException e) { return ""; }
    }

    void css(WebView v, String rules) {
        v.evaluateJavascript("(function(){var s=document.createElement('style');s.textContent=" + JSONObject.quote(rules) + ";(document.head||document.documentElement).appendChild(s)})()", null);
    }

    void switchTo(int i) {
        current = i;
        holder.removeAllViews();
        holder.addView(web(), new FrameLayout.LayoutParams(-1, -1));
        tabsButton.setText(String.valueOf(tabs.size()));
        address.clearFocus();
        showUrl(web(), web().getUrl() == null ? HOME : web().getUrl());
        progress.setVisibility(View.INVISIBLE);
    }

    void closeTab(int i) {
        WebView w = tabs.remove(i);
        holder.removeView(w);
        w.destroy();
        if (tabs.isEmpty()) newTab(HOME);
        else switchTo(Math.min(current > i ? current - 1 : current, tabs.size() - 1));
    }

    interface Pick { void pick(int i); }
    Dialog sheet(String title, View content) {
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = column();
        GradientDrawable g = new GradientDrawable(); g.setColor(BAR);
        float r = dp(24); g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        panel.setBackground(g); panel.setPadding(dp(8), dp(12), dp(8), dp(16));
        TextView head = label(title, null); head.setTextColor(ACCENT); head.setTextSize(19);
        panel.addView(head);
        ScrollView scroll = new ScrollView(this); scroll.addView(content);
        panel.addView(scroll);
        d.setContentView(panel);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.setGravity(Gravity.BOTTOM);
        d.show();
        w.setLayout(-1, -2);
        return d;
    }

    LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }

    TextView label(String text, View.OnClickListener l) {
        TextView t = new TextView(this);
        t.setText(text); t.setTextColor(FG); t.setTextSize(16); t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setPadding(dp(16), dp(14), dp(16), dp(14));
        if (l != null) { t.setOnClickListener(l); t.setBackgroundResource(themeRes(android.R.attr.selectableItemBackground)); }
        return t;
    }

    void choose(String title, List<String> items, final Pick p) {
        LinearLayout list = column();
        final Dialog[] d = new Dialog[1];
        for (int i = 0; i < items.size(); i++) {
            final int n = i;
            list.addView(label(items.get(i), new View.OnClickListener() { public void onClick(View x) { d[0].dismiss(); p.pick(n); } }));
        }
        d[0] = sheet(title, list);
    }

    void showTabs() {
        List<String> items = new ArrayList<String>();
        items.add("＋ Tab nou");
        items.add("✕ Închide tabul curent");
        for (int i = 0; i < tabs.size(); i++) {
            String t = tabs.get(i).getTitle();
            items.add((i == current ? "● " : "○ ") + (t == null || t.length() == 0 || t.startsWith("https://tagi.home") ? "Acasă" : t));
        }
        choose("Taburi", items, new Pick() { public void pick(int i) {
            if (i == 0) newTab(HOME); else if (i == 1) closeTab(current); else switchTo(i - 2); } });
    }

    void showExtensions() {
        final String[] keys = {"adblock", "dark", "noimages", "desktop"};
        String[] names = {"Blocare reclame (și YouTube)", "Mod întunecat pe site-uri", "Economie de date", "Versiune desktop"};
        LinearLayout list = column();
        final Dialog[] d = new Dialog[1];
        for (int i = 0; i < keys.length; i++) {
            final String key = keys[i];
            Switch sw = new Switch(this);
            sw.setText(names[i]); sw.setTextColor(FG); sw.setTextSize(16);
            sw.setPadding(dp(16), dp(13), dp(16), dp(13));
            sw.setChecked(prefs.getBoolean(key, key.equals("adblock")));
            sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton b, boolean c) {
                    prefs.edit().putBoolean(key, c).apply();
                    if (key.equals("adblock")) adblock = c;
                    for (WebView t : tabs) applySettings(t);
                    web().reload();
                }});
            list.addView(sw);
        }
        list.addView(label("Scripturile mele  ›", new View.OnClickListener() { public void onClick(View v) { d[0].dismiss(); showScripts(); } }));
        d[0] = sheet("Extensii", list);
    }

    Switch toggle(String text, boolean on, CompoundButton.OnCheckedChangeListener l) {
        Switch sw = new Switch(this);
        sw.setText(text); sw.setTextColor(FG); sw.setTextSize(16);
        sw.setPadding(dp(16), dp(13), dp(16), dp(13));
        sw.setChecked(on); sw.setOnCheckedChangeListener(l);
        return sw;
    }

    TextView action(String text, View.OnClickListener l) {
        TextView t = new TextView(this);
        t.setText(text); t.setTextColor(BG); t.setTextSize(16); t.setGravity(Gravity.CENTER);
        t.setBackground(round(ACCENT, 24)); t.setPadding(dp(16), dp(13), dp(16), dp(13));
        t.setOnClickListener(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(dp(12), dp(10), dp(12), 0);
        t.setLayoutParams(p);
        return t;
    }

    void showScripts() {
        final JSONArray scripts = list("scripts");
        LinearLayout list = column();
        final Dialog[] d = new Dialog[1];
        for (int i = 0; i < PRESETS.length; i++) {
            final String key = "preset" + i;
            list.addView(toggle(PRESETS[i][0], prefs.getBoolean(key, false), new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton b, boolean c) { prefs.edit().putBoolean(key, c).apply(); web().reload(); }}));
        }
        for (int i = 0; i < scripts.length(); i++) {
            final JSONObject o = scripts.optJSONObject(i);
            final int n = i;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(toggle(o.optString("name"), o.optBoolean("on", true), new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton b, boolean c) {
                    try { o.put("on", c); } catch (JSONException e) { return; }
                    save("scripts", scripts); web().reload();
                }}), new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(label("✕", new View.OnClickListener() { public void onClick(View v) {
                scripts.remove(n); save("scripts", scripts); web().reload(); d[0].dismiss(); showScripts(); } }));
            list.addView(row);
        }
        list.addView(action("＋ Adaugă scriptul meu", new View.OnClickListener() { public void onClick(View v) { d[0].dismiss(); addScript(); } }));
        list.addView(action("⚡ Generează script", new View.OnClickListener() { public void onClick(View v) { d[0].dismiss(); showGenerator(); } }));
        d[0] = sheet("Scripturi", list);
    }

    EditText field(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint); e.setTextColor(FG); e.setHintTextColor(0xFF9A93B5); e.setTextSize(15);
        e.setBackground(round(BG, 16)); e.setPadding(dp(16), dp(13), dp(16), dp(13));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(dp(12), dp(6), dp(12), dp(6));
        e.setLayoutParams(p);
        return e;
    }

    void showGenerator() {
        choose("Ce să facă scriptul?", Arrays.asList(Gen.NAMES), new Pick() { public void pick(int i) { generate(i); } });
    }

    void generate(final int type) {
        LinearLayout box = column();
        final Dialog[] d = new Dialog[1];
        final EditText first = field(Gen.FIRST[type] == null ? "" : Gen.FIRST[type]);
        final EditText second = field(Gen.SECOND);
        final EditText site = field("Doar pe site-ul (gol = toate)");
        first.setSingleLine(true); second.setSingleLine(true); site.setSingleLine(true);
        if (Gen.FIRST[type] != null) box.addView(first);
        if (type == Gen.REPLACE) box.addView(second);
        box.addView(site);
        box.addView(action("Generează", new View.OnClickListener() { public void onClick(View v) {
            String code;
            try { code = Gen.make(type, first.getText().toString(), second.getText().toString(), site.getText().toString()); }
            catch (IllegalArgumentException e) { toast(e.getMessage()); return; }
            d[0].dismiss();
            addScript(Gen.NAMES[type], code);
        }}));
        d[0] = sheet(Gen.NAMES[type], box);
        d[0].getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }

    void addScript() { addScript("", ""); }

    void addScript(String startName, String startCode) {
        LinearLayout box = column();
        final Dialog[] d = new Dialog[1];
        final EditText name = field("Nume");
        name.setSingleLine(true);
        final EditText code = field("Lipește codul JavaScript aici");
        code.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        code.setMinLines(5); code.setMaxLines(8); code.setGravity(Gravity.TOP);
        code.setTypeface(android.graphics.Typeface.MONOSPACE);
        name.setText(startName); code.setText(startCode);
        TextView warn = new TextView(this);
        warn.setText("Adaugă doar cod pe care îl înțelegi: un script străin îți poate fura conturile.");
        warn.setTextColor(0xFFFFC9A8); warn.setTextSize(13); warn.setPadding(dp(16), 0, dp(16), dp(8));
        box.addView(warn); box.addView(name); box.addView(code);
        box.addView(action("Salvează", new View.OnClickListener() { public void onClick(View v) {
            if (code.getText().length() == 0) { toast("Lipește întâi codul"); return; }
            JSONArray a = list("scripts");
            try { a.put(new JSONObject().put("name", name.getText().length() == 0 ? "Script" : name.getText().toString()).put("code", code.getText().toString()).put("on", true)); }
            catch (JSONException e) { return; }
            save("scripts", a); d[0].dismiss(); web().reload(); showScripts();
        }}));
        d[0] = sheet("Script nou", box);
        d[0].getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }

    JSONArray list(String key) {
        try { return new JSONArray(prefs.getString(key, "[]")); } catch (JSONException e) { return new JSONArray(); }
    }
    void save(String key, JSONArray a) { prefs.edit().putString(key, a.toString()).apply(); }

    void remember(String key, String title, String url, int max) {
        JSONArray old = list(key), a = new JSONArray();
        try {
            a.put(new JSONObject().put("t", title == null ? url : title).put("u", url));
            for (int i = 0; i < old.length() && a.length() < max; i++)
                if (!old.getJSONObject(i).optString("u").equals(url)) a.put(old.getJSONObject(i));
        } catch (JSONException e) { return; }
        save(key, a);
    }

    void showSaved(String key, String title) {
        final JSONArray a = list(key);
        if (a.length() == 0) { toast("Nimic aici încă"); return; }
        List<String> items = new ArrayList<String>();
        for (int i = 0; i < a.length(); i++) items.add(a.optJSONObject(i).optString("t"));
        choose(title, items, new Pick() { public void pick(int i) { web().loadUrl(a.optJSONObject(i).optString("u")); } });
    }

    int engine() { return Math.max(0, Math.min(prefs.getInt("engine", 0), ENGINES.length - 1)); }

    void showEngines() {
        List<String> items = new ArrayList<String>();
        for (int i = 0; i < ENGINES.length; i++) items.add((i == engine() ? "●  " : "○  ") + ENGINES[i]);
        choose("Motor de căutare", items, new Pick() { public void pick(int i) {
            prefs.edit().putInt("engine", i).apply();
            for (WebView t : tabs) if (t.getUrl() != null && t.getUrl().startsWith(HOME)) t.reload();
            toast("Cauți acum cu " + ENGINES[i]);
        }});
    }

    boolean hasPin() { return prefs.contains("pin"); }

    void secure() { getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE); }

    String hash(String pin, String salt) {
        try {
            javax.crypto.spec.PBEKeySpec spec = new javax.crypto.spec.PBEKeySpec(pin.toCharArray(), salt.getBytes("UTF-8"), 20000, 256);
            byte[] h = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
            return android.util.Base64.encodeToString(h, android.util.Base64.NO_WRAP);
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    boolean pinMatches(String pin) { return hash(pin, prefs.getString("salt", "")).equals(prefs.getString("pin", "")); }

    interface PinDone { void done(String pin); }

    /** Full-screen PIN pad. With cancel == false it cannot be dismissed. */
    Dialog pinScreen(String title, final boolean cancel, final PinDone next) {
        final Dialog d = new Dialog(this, android.R.style.Theme_Material_NoActionBar) {
            @Override public void onBackPressed() { if (cancel) dismiss(); else moveTaskToBack(true); }
        };
        LinearLayout box = column();
        box.setGravity(Gravity.CENTER); box.setBackgroundColor(BG); box.setPadding(dp(40), dp(24), dp(40), dp(24));
        TextView head = new TextView(this);
        head.setText(title); head.setTextColor(FG); head.setTextSize(22); head.setGravity(Gravity.CENTER);
        final EditText pin = field("4–6 cifre");
        pin.setSingleLine(true); pin.setGravity(Gravity.CENTER); pin.setTextSize(24);
        pin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        pin.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6)});
        box.addView(head); box.addView(pin);
        box.addView(action("Continuă", new View.OnClickListener() { public void onClick(View v) {
            String value = pin.getText().toString();
            if (value.length() < 4) { toast("PIN-ul are cel puțin 4 cifre"); return; }
            pin.setText("");
            next.done(value);
        }}));
        if (cancel) box.addView(label("Anulează", new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } }));
        d.setContentView(box);
        d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        d.show();
        pin.requestFocus();
        return d;
    }

    boolean checkPin(String value) {
        long wait = (prefs.getLong("retryAt", 0) - System.currentTimeMillis()) / 1000;
        if (wait > 0 && wait <= 30) { toast("Așteaptă " + wait + " secunde"); return false; }
        if (pinMatches(value)) { prefs.edit().remove("fails").remove("retryAt").apply(); return true; }
        int fails = prefs.getInt("fails", 0) + 1;
        SharedPreferences.Editor e = prefs.edit().putInt("fails", fails);
        if (fails >= 5) e.putLong("retryAt", System.currentTimeMillis() + 30000);
        e.apply();
        toast("PIN greșit");
        return false;
    }

    void askUnlock() {
        if (isFinishing() || !hasPin() || unlocked || (lock != null && lock.isShowing())) return;
        lock = pinScreen("🔒  Tagi Browser\nIntrodu PIN-ul", false, new PinDone() { public void done(String v) {
            if (checkPin(v)) { unlocked = true; lock.dismiss(); }
        }});
    }

    void newPin() {
        final Dialog[] d = new Dialog[2];
        d[0] = pinScreen("Alege un PIN\nDacă îl uiți, poți doar să ștergi datele aplicației", true, new PinDone() { public void done(final String first) {
            d[0].dismiss();
            d[1] = pinScreen("Scrie PIN-ul încă o dată", true, new PinDone() { public void done(String second) {
                d[1].dismiss();
                if (!first.equals(second)) { toast("PIN-urile nu se potrivesc"); return; }
                String salt = UUID.randomUUID().toString();
                prefs.edit().putString("salt", salt).putString("pin", hash(first, salt)).apply();
                unlocked = true; secure(); toast("Blocarea cu PIN e pornită");
            }});
        }});
    }

    void showLockMenu() {
        if (!hasPin()) { newPin(); return; }
        final Dialog[] d = new Dialog[1];
        d[0] = pinScreen("PIN-ul actual", true, new PinDone() { public void done(String v) {
            if (!checkPin(v)) return;
            d[0].dismiss();
            choose("Blocare cu PIN", Arrays.asList("Schimbă PIN-ul", "Oprește blocarea"), new Pick() { public void pick(int i) {
                if (i == 0) newPin();
                else { prefs.edit().remove("pin").remove("salt").apply(); secure(); toast("Blocarea e oprită"); }
            }});
        }});
    }

    @Override protected void onStart() { super.onStart(); askUnlock(); }

    @Override protected void onStop() {
        super.onStop();
        if (!pickingFile) { unlocked = false; if (hasPin()) { exitFullscreen(); askUnlock(); } }
    }

    String size(long b) {
        if (b < 1024 * 1024) return Math.max(0, b / 1024) + " KB";
        return String.format(Locale.ROOT, "%.1f MB", b / 1048576.0);
    }

    void openDownload(long id) {
        DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        Uri u = dm.getUriForDownloadedFile(id);
        if (u == null) { toast("Fișierul nu mai există"); return; }
        Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(u, dm.getMimeTypeForDownloadedFile(id));
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivity(i); }
        catch (Exception e) { toast("Nicio aplicație nu poate deschide fișierul"); }
    }

    void fillDownloads(final LinearLayout list) {
        list.removeAllViews();
        final DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        android.database.Cursor c = dm.query(new DownloadManager.Query());
        if (c == null || !c.moveToFirst()) {
            list.addView(label("Nicio descărcare încă", null));
            if (c != null) c.close();
            return;
        }
        do {
            final long id = c.getLong(c.getColumnIndex(DownloadManager.COLUMN_ID));
            String name = c.getString(c.getColumnIndex(DownloadManager.COLUMN_TITLE));
            final int status = c.getInt(c.getColumnIndex(DownloadManager.COLUMN_STATUS));
            long done = c.getLong(c.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
            long total = c.getLong(c.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
            String state;
            if (status == DownloadManager.STATUS_SUCCESSFUL) state = "✅ Gata · " + size(total) + " · apasă ca să deschizi";
            else if (status == DownloadManager.STATUS_FAILED) state = "❌ A eșuat";
            else if (status == DownloadManager.STATUS_PAUSED) state = "⏸ În așteptare · " + size(done);
            else state = "⬇ Se descarcă · " + size(done) + (total > 0 ? " din " + size(total) + " (" + done * 100 / total + "%)" : "");
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout info = column();
            TextView t = label(name, null); t.setPadding(dp(16), dp(10), dp(8), 0);
            TextView st = label(state, null); st.setPadding(dp(16), dp(2), dp(8), dp(6)); st.setTextSize(13); st.setTextColor(0xFFB9B2D6);
            info.addView(t); info.addView(st);
            if (status == DownloadManager.STATUS_RUNNING && total > 0) {
                ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
                bar.setProgress((int) (done * 100 / total));
                bar.getProgressDrawable().setColorFilter(ACCENT, android.graphics.PorterDuff.Mode.SRC_IN);
                bar.setPadding(dp(16), 0, dp(8), 0);
                info.addView(bar, new LinearLayout.LayoutParams(-1, dp(6)));
            }
            info.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (status == DownloadManager.STATUS_SUCCESSFUL) openDownload(id); }});
            row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(label("✕", new View.OnClickListener() { public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this).setTitle("Ștergi descărcarea?").setMessage("Fișierul va fi șters din telefon.")
                    .setPositiveButton("Șterge", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) { dm.remove(id); fillDownloads(list); }})
                    .setNegativeButton("Anulează", null).show();
            }}));
            list.addView(row);
        } while (c.moveToNext());
        c.close();
    }

    void showDownloads() {
        final LinearLayout list = column();
        fillDownloads(list);
        final Dialog d = sheet("Descărcări", list);
        final Handler h = new Handler(Looper.getMainLooper());
        h.postDelayed(new Runnable() { public void run() {
            if (!d.isShowing()) return;
            fillDownloads(list);
            h.postDelayed(this, 1000);
        }}, 1000);
    }

    void showMenu() {
        choose("Tagi Browser", Arrays.asList("☆ Salvează la favorite", "★ Favorite", "🕘 Istoric", "↗ Trimite linkul", "🗑 Șterge datele de navigare", "🔍 Motor de căutare: " + ENGINES[engine()], "🔒 Blocare cu PIN: " + (hasPin() ? "pornită" : "oprită"), "⬇ Descărcări"), new Pick() { public void pick(int i) {
            String url = web().getUrl();
            boolean page = url != null && !url.startsWith(HOME);
            if (i == 0) { if (page) { remember("favorites", web().getTitle(), url, 200); toast("Salvat"); } }
            else if (i == 1) showSaved("favorites", "Favorite");
            else if (i == 2) showSaved("history", "Istoric");
            else if (i == 3) { if (page) startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url), "Trimite")); }
            else if (i == 5) showEngines();
            else if (i == 6) showLockMenu();
            else if (i == 7) showDownloads();
            else {
                prefs.edit().remove("history").putLong("clearedAt", System.currentTimeMillis()).apply();
                CookieManager.getInstance().removeAllCookies(null);
                WebStorage.getInstance().getOrigins(new ValueCallback<Map>() { public void onReceiveValue(Map m) {
                    for (Object o : m.keySet()) if (!String.valueOf(o).contains("tagi.home")) WebStorage.getInstance().deleteOrigin(String.valueOf(o));
                }});
                for (WebView t : tabs) { t.clearCache(true); t.clearHistory(); }
                toast("Istoric, cookie-uri și cache șterse");
            }
        }});
    }

    void exitFullscreen() {
        if (fullscreen == null) return;
        root.removeView(fullscreen); fullscreen = null;
        getWindow().getDecorView().setSystemUiVisibility(0);
        fullscreenCallback.onCustomViewHidden();
    }

    @Override public void onBackPressed() {
        if (fullscreen != null) exitFullscreen();
        else if (web().canGoBack()) web().goBack();
        else if (tabs.size() > 1) closeTab(current);
        else super.onBackPressed();
    }

    @Override protected void onPause() { super.onPause(); for (WebView w : tabs) w.onPause(); }
    @Override protected void onResume() { super.onResume(); for (WebView w : tabs) w.onResume(); }
}
