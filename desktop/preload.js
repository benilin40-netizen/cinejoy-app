const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('CineJoyDesktop', {
  toggleMiniPlayer: () => ipcRenderer.invoke('cinejoy:toggle-mini-player'),
  isMiniPlayer: () => ipcRenderer.invoke('cinejoy:is-mini-player'),
  retryLoad: () => ipcRenderer.invoke('cinejoy:retry-load'),
});
