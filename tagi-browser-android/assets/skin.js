(function () {
  if (document.getElementById('tagi-bar') || !document.body) return;
  var q = new URLSearchParams(location.search).get('q') || (document.querySelector('input[name=q]') || {}).value || '';
  var e = encodeURIComponent(q);
  var s = document.createElement('style');
  s.textContent = 'html,body,.body--html,.site-wrapper-border,#header,.header,.serp__results,.results{background:#22242a!important;color:#e8eaed!important;border:0!important}'
    + '.header__logo-wrap{display:none!important}'
    + '.search__input{background:#383b42!important;color:#fff!important}'
    + '.result{border-bottom:8px solid #16171b!important;padding:16px!important;margin:0!important}'
    + '.result__a{color:#a8c7fa!important;font-size:19px!important}.result__snippet,.result__snippet b{color:#c2c6cc!important}.result__url{color:#9fd8b8!important}'
    + '#tagi-bar{font-family:sans-serif;background:#22242a}#tagi-bar header{display:grid;grid-template-columns:44px 1fr 44px;align-items:center;padding:8px 12px}'
    + '#tagi-bar header a{color:#fff;text-decoration:none;font-size:26px}#tagi-bar img{width:130px;display:block;margin:auto}'
    + '#tagi-bar nav{display:flex;overflow-x:auto;border-bottom:1px solid #4b4f57}#tagi-bar nav a{color:#9aa0a6;text-decoration:none;padding:12px;white-space:nowrap;font-size:15px}'
    + '#tagi-bar nav a.on{color:#fff;border-bottom:3px solid #fff}#tagi-bar small{display:block;color:#9aa0a6;padding:8px 14px;font-size:12px}';
  document.head.appendChild(s);
  var bar = document.createElement('div'); bar.id = 'tagi-bar';
  var head = document.createElement('header'), menu = document.createElement('a'), logo = document.createElement('img');
  menu.href = 'https://tagi.home/menu'; menu.textContent = '☰';
  logo.src = 'https://tagi.home/logo.png'; logo.alt = 'Tagi';
  head.appendChild(menu); head.appendChild(logo); bar.appendChild(head);
  var nav = document.createElement('nav');
  [['Toate', location.href, 'on'], ['Wikipedia', 'https://tagi.home/search?q=' + e], ['Imagini', 'https://tagi.home/search?t=img&q=' + e],
   ['Google', 'https://www.google.com/search?q=' + e], ['Video', 'https://m.youtube.com/results?search_query=' + e]].forEach(function (t) {
    var a = document.createElement('a'); a.textContent = t[0]; a.href = t[1]; if (t[2]) a.className = t[2]; nav.appendChild(a);
  });
  bar.appendChild(nav);
  var note = document.createElement('small'); note.textContent = 'Rezultate web de la DuckDuckGo'; bar.appendChild(note);
  document.body.insertBefore(bar, document.body.firstChild);
})();
