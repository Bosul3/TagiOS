const { app, BrowserWindow, ipcMain, protocol, session, net, shell, Menu } = require('electron');
const fs = require('fs'), path = require('path');
const read = (f) => fs.readFileSync(path.join(__dirname, f));
protocol.registerSchemesAsPrivileged([{ scheme: 'tagi', privileges: { standard: true, secure: true, supportFetchAPI: true } }]);

const blocked = new Set(read('blocklist.txt').toString().split(/\s+/).filter(Boolean));
let adblock = true, count = 0, win;
function isAd(host) {
  for (let h = host; h.includes('.'); h = h.slice(h.indexOf('.') + 1)) if (blocked.has(h)) return true;
  return false;
}

async function webResults(q, next) {
  try {
    const r = await net.fetch('https://html.duckduckgo.com/html/?kl=ro-ro&q=' + encodeURIComponent(q || ''), {
      method: next ? 'POST' : 'GET', body: next || undefined,
      headers: next ? { 'Content-Type': 'application/x-www-form-urlencoded' } : {},
      signal: AbortSignal.timeout(10000)
    });
    return await r.text();
  } catch (e) { return ''; }
}

async function serve(request) {
  const u = new URL(request.url);
  const send = (body, type) => new Response(body, { headers: { 'content-type': type } });
  if (u.pathname === '/web') return send(await webResults(u.searchParams.get('q'), u.searchParams.get('next')), 'text/plain; charset=utf-8');
  if (u.pathname === '/logo.png') return send(read('logo.png'), 'image/png');
  const page = u.pathname === '/search' ? 'search.html' : 'home.html';
  const html = read(page).toString().replaceAll('https://tagi.home', 'tagi://home')
    .replaceAll('https://duckduckgo.com/" ', 'tagi://home/search" ').replaceAll('https://duckduckgo.com/">', 'tagi://home/search">')
    .replaceAll('__CLEARED__', '0').replaceAll('https://m.youtube.com', 'https://www.youtube.com');
  return send(html, 'text/html; charset=utf-8');
}

app.whenReady().then(() => {
  const web = session.fromPartition('persist:web');
  web.protocol.handle('tagi', serve);
  web.setUserAgent(web.getUserAgent().replace(/ (Electron|tagi-browser|TagiBrowser)\/\S+/gi, '').replace(/ Tagi Browser\/\S+/, ''));
  web.setPermissionRequestHandler((wc, permission, done) => done(permission === 'fullscreen'));
  web.webRequest.onBeforeRequest((d, done) => {
    let ad = false;
    try { ad = adblock && d.resourceType !== 'mainFrame' && isAd(new URL(d.url).hostname); } catch (e) {}
    if (ad && win) win.webContents.send('blocked', ++count);
    done({ cancel: ad });
  });
  web.on('will-download', (e, item) => {
    const id = String(Date.now()) + Math.random();
    const report = (state) => win && win.webContents.send('download', {
      id, name: item.getFilename(), got: item.getReceivedBytes(), total: item.getTotalBytes(), state, file: item.getSavePath() });
    item.on('updated', () => report('progressing'));
    item.once('done', (ev, state) => report(state));
  });
  Menu.setApplicationMenu(null);
  win = new BrowserWindow({ width: 1200, height: 800, minWidth: 700, minHeight: 500, backgroundColor: '#1c2440', icon: path.join(__dirname, 'logo.png'),
    webPreferences: { preload: path.join(__dirname, 'preload.js'), webviewTag: true } });
  win.loadFile(path.join(__dirname, 'ui.html'));
});

app.on('web-contents-created', (e, wc) => {
  wc.on('will-attach-webview', (ev, prefs) => { delete prefs.preload; prefs.nodeIntegration = false; prefs.contextIsolation = true; });
  if (wc.getType() !== 'webview') return;
  wc.setWindowOpenHandler(({ url }) => { if (/^https?:/.test(url)) win.webContents.send('open', url); return { action: 'deny' }; });
  wc.on('before-input-event', (ev, i) => {
    if (i.type === 'keyDown' && (i.control || i.meta) && 'twlr'.includes(i.key.toLowerCase())) { ev.preventDefault(); win.webContents.send('key', i.key.toLowerCase()); }
  });
});
ipcMain.handle('youtube', () => read('youtube.js').toString());
ipcMain.on('adblock', (e, on) => { adblock = !!on; });
ipcMain.on('show', (e, file) => { if (file) shell.showItemInFolder(file); });
ipcMain.handle('clear', async () => { const s = session.fromPartition('persist:web'); await s.clearCache(); await s.clearStorageData({ storages: ['cookies'] }); });
app.on('window-all-closed', () => app.quit());
