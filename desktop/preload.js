const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('breakingNewsDesktop', {
  getState: () => ipcRenderer.invoke('bn:get-state'),
  goBack: () => ipcRenderer.send('bn:go-back'),
  goForward: () => ipcRenderer.send('bn:go-forward'),
  refresh: () => ipcRenderer.send('bn:refresh'),
  goHome: () => ipcRenderer.send('bn:go-home'),
  scrollDown: () => ipcRenderer.send('bn:scroll-down'),
  scrollTop: () => ipcRenderer.send('bn:scroll-top'),
  openExternal: () => ipcRenderer.send('bn:open-external'),
  toggleAlwaysOnTop: () => ipcRenderer.send('bn:toggle-top'),
  toggleHourlyRefresh: () => ipcRenderer.send('bn:toggle-hourly'),
  toggleNotifications: () => ipcRenderer.send('bn:toggle-notifications'),
  setLanguage: (lang) => ipcRenderer.send('bn:set-lang', lang),
  onStateChange: (callback) => {
    ipcRenderer.on('bn:state', (_event, payload) => callback(payload));
  }
});
