(function () {
  if (window.__tagi) return;
  window.__tagi = 1;
  var keys = ['adPlacements', 'playerAds', 'adSlots'];
  function clean(o) {
    if (o && typeof o === 'object') {
      keys.forEach(function (k) { delete o[k]; if (o.playerResponse) delete o.playerResponse[k]; });
    }
    return o;
  }
  var parse = JSON.parse;
  JSON.parse = function () { return clean(parse.apply(this, arguments)); };
  if (window.Response) {
    var json = Response.prototype.json;
    Response.prototype.json = function () { return json.apply(this, arguments).then(clean); };
  }
  clean(window.ytInitialPlayerResponse);
  var css = 'ytm-promoted-sparkles-web-renderer,ytm-promoted-video-renderer,ytm-companion-ad-renderer,ytm-companion-slot,ad-slot-renderer,ytm-ad-slot-renderer,.ytp-ad-overlay-container,.ytp-ad-image-overlay,#masthead-ad,ytd-ad-slot-renderer{display:none!important}';
  var muted = false;
  setInterval(function () {
    var root = document.head || document.documentElement;
    if (root && !document.getElementById('tagi-css')) {
      var s = document.createElement('style'); s.id = 'tagi-css'; s.textContent = css; root.appendChild(s);
    }
    var video = document.querySelector('video');
    var ad = document.querySelector('.ad-showing, .ad-interrupting');
    if (ad && video) {
      if (!video.muted) { video.muted = true; muted = true; }
      if (isFinite(video.duration) && video.duration > 0) video.currentTime = video.duration;
      var skip = document.querySelector('.ytp-ad-skip-button, .ytp-ad-skip-button-modern, .ytp-skip-ad-button');
      if (skip) skip.click();
    } else if (muted && video) { video.muted = false; muted = false; }
  }, 250);
})();
