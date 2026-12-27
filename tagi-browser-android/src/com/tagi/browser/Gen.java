package com.tagi.browser;

/** Builds user scripts from a few choices. No Android imports, so it runs on a desktop JVM too. */
public class Gen {
    public static final String[] NAMES = {"Schimbă culoarea fundalului", "Mărește sau micșorează textul", "Schimbă viteza video",
        "Ascunde ce atingi", "Ascunde paragrafele cu un cuvânt", "Înlocuiește un cuvânt", "Reîncarcă pagina automat", "Derulare automată"};
    public static final String[] FIRST = {"Culoare (ex: negru, roz, #223344)", "Mărime în % (ex: 120)", "Viteză (ex: 1.5)",
        null, "Cuvântul de ascuns", "Cuvântul vechi", "La câte secunde (minim 5)", "Viteză 1–10"};
    public static final String SECOND = "Cuvântul nou";
    public static final int REPLACE = 5;

    static String quote(String s) {
        StringBuilder b = new StringBuilder("'");
        for (char c : s.toCharArray()) {
            if (c == '\'' || c == '\\') b.append('\\').append(c);
            else if (c < 32 || c == '\u2028' || c == '\u2029') b.append(' ');
            else b.append(c);
        }
        return b.append('\'').toString();
    }

    static double number(String s, double min, double max) {
        double n;
        try { n = Double.parseDouble(s.replace(',', '.').replace("%", "").trim()); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Scrie un număr"); }
        if (!(n >= min && n <= max)) throw new IllegalArgumentException("Alege un număr între " + (int) Math.ceil(min) + " și " + (int) max);
        return n;
    }

    static String color(String s) {
        String[][] names = {{"negru","#000000"},{"alb","#ffffff"},{"rosu","#c0392b"},{"roșu","#c0392b"},{"verde","#1e8449"},{"albastru","#1f4e9a"},
            {"galben","#f7dc6f"},{"roz","#f5a9c8"},{"mov","#6c3483"},{"gri","#555555"},{"portocaliu","#e67e22"}};
        String t = s.trim().toLowerCase();
        for (String[] n : names) if (n[0].equals(t)) return n[1];
        if (t.matches("#[0-9a-f]{6}")) return t;
        throw new IllegalArgumentException("Nu știu culoarea asta");
    }

    /** site may be empty, meaning every site. Throws IllegalArgumentException with a message for the user. */
    public static String make(int type, String a, String b, String site) {
        a = a.trim();
        if (FIRST[type] != null && a.length() == 0) throw new IllegalArgumentException("Completează câmpul");
        String code;
        switch (type) {
            case 0: code = "var s=document.createElement('style');s.textContent='html,body,div,main,article,section{background-color:" + color(a) + "!important}';document.head.appendChild(s);"; break;
            case 1: code = "document.body.style.zoom=" + number(a, 50, 250) / 100 + ";"; break;
            case 2: code = "setInterval(function(){document.querySelectorAll('video').forEach(function(v){v.playbackRate=" + number(a, 0.25, 4) + "})},1000);"; break;
            case 3: code = "document.addEventListener('click',function(e){e.preventDefault();e.stopPropagation();var t=e.target;if(t!==document.body&&t!==document.documentElement)t.style.display='none'},true);"; break;
            case 4: code = "var w=" + quote(a.toLowerCase()) + ";document.querySelectorAll('p,li,h1,h2,h3').forEach(function(e){if(e.textContent.toLowerCase().indexOf(w)>=0)e.style.display='none'});"; break;
            case 5: code = "var a=" + quote(a) + ",b=" + quote(b) + ",w=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT),n;while(n=w.nextNode()){var p=n.parentNode.nodeName;if(p!=='SCRIPT'&&p!=='STYLE'&&n.nodeValue.indexOf(a)>=0)n.nodeValue=n.nodeValue.split(a).join(b)}"; break;
            case 6: code = "setTimeout(function(){location.reload()}," + (long) (number(a, 5, 86400) * 1000) + ");"; break;
            default: code = "setInterval(function(){scrollBy(0," + (int) number(a, 1, 10) + ")},40);";
        }
        site = site.trim().toLowerCase().replaceFirst("^https?://", "").replaceFirst("/.*$", "");
        if (site.length() > 0) code = "if(location.hostname===" + quote(site) + "||location.hostname.endsWith(" + quote("." + site) + ")){" + code + "}";
        return code;
    }
}
