const { contextBridge, ipcRenderer } = require('electron');
contextBridge.exposeInMainWorld('tagi', {
  adblock: (on) => ipcRenderer.send('adblock', on),
  show: (file) => ipcRenderer.send('show', file),
  youtube: () => ipcRenderer.invoke('youtube'),
  clear: () => ipcRenderer.invoke('clear'),
  on: (name, fn) => { if (['blocked', 'open', 'download', 'key'].includes(name)) ipcRenderer.on(name, (e, v) => fn(v)); }
});
