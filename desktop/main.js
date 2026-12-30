const {
  app,
  BrowserWindow,
  Menu,
  Notification,
  Tray,
  WebContentsView,
  ipcMain,
  nativeImage,
  session,
  shell
} = require('electron');
const fs = require('fs');
const path = require('path');

const SITE_URL = 'https://breakingnews.lk/';
const HEADER_HEIGHT = 64;
const HOUR_MS = 60 * 60 * 1000;
const SETTINGS_FILE = path.join(app.getPath('userData'), 'breakingnews-settings.json');
const ICON_PNG = path.join(__dirname, 'assets', 'icon.png');
const ICON_ICO = path.join(__dirname, 'assets', 'icon.ico');

const DEFAULT_SETTINGS = {
  width: 1200,
  height: 820,
  alwaysOnTop: false,
  hourlyRefreshEnabled: true,
  notificationsEnabled: true,
  minimizeToTray: true
};

let mainWindow = null;
let siteView = null;
let tray = null;
let isQuitting = false;
let settings = { ...DEFAULT_SETTINGS };
let nextRefreshAt = Date.now() + HOUR_MS;
let lastSyncAt = null;
let isLoading = true;
let lastSeenTitle = '';

function loadSettings() {
  try {
    if (fs.existsSync(SETTINGS_FILE)) {
      const parsed = JSON.parse(fs.readFileSync(SETTINGS_FILE, 'utf8'));
      return { ...DEFAULT_SETTINGS, ...parsed };
    }
  } catch (_) {}
  return { ...DEFAULT_SETTINGS };
}

function saveSettings() {
  try {
    fs.writeFileSync(SETTINGS_FILE, JSON.stringify(settings, null, 2), 'utf8');
  } catch (_) {}
}

function getAppIcon() {
  const target = process.platform === 'win32' && fs.existsSync(ICON_ICO) ? ICON_ICO : ICON_PNG;
  return nativeImage.createFromPath(target);
}

function isBreakingNewsHost(rawUrl) {
  try {
    const parsed = new URL(rawUrl);
    return parsed.hostname === 'breakingnews.lk' || parsed.hostname.endsWith('.breakingnews.lk');
  } catch (_) {
    return false;
  }
}

function formatCountdown(targetMs) {
  if (!settings.hourlyRefreshEnabled) return 'Paused';
  const remainingSec = Math.max(0, Math.floor((targetMs - Date.now()) / 1000));
  const mins = Math.floor(remainingSec / 60);
  const secs = remainingSec % 60;
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}

function buildUiState() {
  const wc = siteView ? siteView.webContents : null;
  return {
    url: wc ? wc.getURL() : SITE_URL,
    canGoBack: wc ? wc.navigationHistory.canGoBack() : false,
    canGoForward: wc ? wc.navigationHistory.canGoForward() : false,
    isLoading,
    alwaysOnTop: settings.alwaysOnTop,
    hourlyRefreshEnabled: settings.hourlyRefreshEnabled,
    notificationsEnabled: settings.notificationsEnabled,
    countdown: formatCountdown(nextRefreshAt),
    lastSyncLabel: lastSyncAt
      ? new Date(lastSyncAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
      : 'Refreshing…'
  };
}

function pushUiState() {
  if (mainWindow && !mainWindow.isDestroyed()) {
    mainWindow.webContents.send('bn:state', buildUiState());
  }
}

function layoutSiteView() {
  if (!mainWindow || !siteView || mainWindow.isDestroyed()) return;
  const [contentWidth, contentHeight] = mainWindow.getContentSize();
  siteView.setBounds({
    x: 0,
    y: HEADER_HEIGHT,
    width: contentWidth,
    height: Math.max(0, contentHeight - HEADER_HEIGHT)
  });
}

function showDesktopNotification(title, body) {
  if (!settings.notificationsEnabled || !Notification.isSupported()) return;
  try {
    const notification = new Notification({
      title,
      body,
      icon: getAppIcon(),
      silent: false
    });
    notification.on('click', () => {
      if (mainWindow) {
        if (mainWindow.isMinimized()) mainWindow.restore();
        mainWindow.show();
        mainWindow.focus();
      }
    });
    notification.show();
  } catch (_) {}
}

function performRefresh({ isAutoHourly = false } = {}) {
  if (!siteView || siteView.webContents.isDestroyed()) return;
  nextRefreshAt = Date.now() + HOUR_MS;
  isLoading = true;
  pushUiState();

  const wc = siteView.webContents;
  if (wc.getURL() && wc.getURL().startsWith('http')) {
    wc.reload();
  } else {
    wc.loadURL(SITE_URL);
  }

  if (isAutoHourly) {
    showDesktopNotification(
      'BreakingNews.lk — Hourly Update',
      'Checking breakingnews.lk for the latest news, posts, and videos.'
    );
  }
}

function rebuildTrayMenu() {
  if (!tray) return;
  const menu = Menu.buildFromTemplate([
    {
      label: 'Open BreakingNews.lk',
      click: () => {
        if (mainWindow) {
          mainWindow.show();
          mainWindow.focus();
        }
      }
    },
    {
      label: 'Refresh Now',
      click: () => performRefresh({ isAutoHourly: false })
    },
    { type: 'separator' },
    {
      label: 'Hourly Auto-Refresh',
      type: 'checkbox',
      checked: settings.hourlyRefreshEnabled,
      click: (item) => {
        settings.hourlyRefreshEnabled = item.checked;
        if (item.checked) nextRefreshAt = Date.now() + HOUR_MS;
        saveSettings();
        pushUiState();
      }
    },
    {
      label: 'Desktop Notifications',
      type: 'checkbox',
      checked: settings.notificationsEnabled,
      click: (item) => {
        settings.notificationsEnabled = item.checked;
        saveSettings();
        pushUiState();
      }
    },
    {
      label: 'Always on Top',
      type: 'checkbox',
      checked: settings.alwaysOnTop,
      click: (item) => {
        settings.alwaysOnTop = item.checked;
        if (mainWindow) mainWindow.setAlwaysOnTop(item.checked);
        saveSettings();
        pushUiState();
      }
    },
    { type: 'separator' },
    {
      label: 'Open breakingnews.lk in Browser',
      click: () => shell.openExternal(siteView ? siteView.webContents.getURL() || SITE_URL : SITE_URL)
    },
    {
      label: 'Quit BreakingNews.lk',
      click: () => {
        isQuitting = true;
        app.quit();
      }
    }
  ]);
  tray.setContextMenu(menu);
}

function createWindow() {
  settings = loadSettings();

  const persistentSession = session.fromPartition('persist:breakingnews');

  mainWindow = new BrowserWindow({
    width: settings.width,
    height: settings.height,
    minWidth: 420,
    minHeight: 560,
    backgroundColor: '#0A0A0A',
    title: 'BreakingNews.lk — TRUTH MUST BE TOLD',
    icon: getAppIcon(),
    alwaysOnTop: settings.alwaysOnTop,
    autoHideMenuBar: true,
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true
    }
  });

  mainWindow.loadFile(path.join(__dirname, 'shell.html'));

  siteView = new WebContentsView({
    webPreferences: {
      session: persistentSession,
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
      spellcheck: false
    }
  });

  mainWindow.contentView.addChildView(siteView);
  layoutSiteView();

  const wc = siteView.webContents;

  wc.setWindowOpenHandler(({ url }) => {
    if (isBreakingNewsHost(url)) {
      wc.loadURL(url);
    } else if (url.startsWith('http://') || url.startsWith('https://')) {
      shell.openExternal(url);
    }
    return { action: 'deny' };
  });

  wc.on('will-navigate', (event, url) => {
    if (!isBreakingNewsHost(url) && (url.startsWith('http://') || url.startsWith('https://'))) {
      event.preventDefault();
      shell.openExternal(url);
    }
  });

  wc.on('did-start-loading', () => {
    isLoading = true;
    pushUiState();
  });

  wc.on('did-stop-loading', () => {
    isLoading = false;
    const title = wc.getTitle() || '';
    const isChallenge = title.toLowerCase().includes('one moment');
    if (!isChallenge) {
      lastSyncAt = Date.now();
      if (lastSeenTitle && title && title !== lastSeenTitle) {
        lastSeenTitle = title;
      } else if (!lastSeenTitle && title) {
        lastSeenTitle = title;
      }
    }
    pushUiState();
  });

  wc.on('did-navigate', () => pushUiState());
  wc.on('did-navigate-in-page', () => pushUiState());

  wc.on('enter-html-full-screen', () => {
    if (!mainWindow || mainWindow.isDestroyed()) return;
    const [w, h] = mainWindow.getContentSize();
    siteView.setBounds({ x: 0, y: 0, width: w, height: h });
  });

  wc.on('leave-html-full-screen', () => {
    layoutSiteView();
  });

  wc.on('before-input-event', (event, input) => {
    if (input.type !== 'keyDown') return;
    if (input.key === 'F5' || (input.control && input.key.toLowerCase() === 'r')) {
      event.preventDefault();
      performRefresh();
    } else if (input.alt && input.key === 'ArrowLeft' && wc.navigationHistory.canGoBack()) {
      event.preventDefault();
      wc.navigationHistory.goBack();
    } else if (input.alt && input.key === 'ArrowRight' && wc.navigationHistory.canGoForward()) {
      event.preventDefault();
      wc.navigationHistory.goForward();
    } else if (input.control && input.key === 'Home') {
      event.preventDefault();
      wc.executeJavaScript('window.scrollTo({ top: 0, behavior: "smooth" });').catch(() => {});
    }
  });

  wc.loadURL(SITE_URL);

  mainWindow.on('resize', () => {
    layoutSiteView();
    if (!mainWindow.isMaximized()) {
      const [w, h] = mainWindow.getSize();
      settings.width = w;
      settings.height = h;
      saveSettings();
    }
  });

  mainWindow.on('close', (event) => {
    if (!isQuitting && settings.minimizeToTray && tray) {
      event.preventDefault();
      mainWindow.hide();
    }
  });

  try {
    tray = new Tray(getAppIcon());
    tray.setToolTip('BreakingNews.lk — Hourly Auto-Sync');
    tray.on('double-click', () => {
      if (mainWindow) {
        mainWindow.show();
        mainWindow.focus();
      }
    });
    rebuildTrayMenu();
  } catch (_) {}

  // Tick every second for the live hourly countdown & auto-refresh at 00:00
  setInterval(() => {
    if (settings.hourlyRefreshEnabled && Date.now() >= nextRefreshAt) {
      performRefresh({ isAutoHourly: true });
    } else {
      pushUiState();
    }
  }, 1000);
}

// IPC Handlers
ipcMain.handle('bn:get-state', () => buildUiState());
ipcMain.on('bn:go-back', () => {
  if (siteView && siteView.webContents.navigationHistory.canGoBack()) {
    siteView.webContents.navigationHistory.goBack();
  }
});
ipcMain.on('bn:go-forward', () => {
  if (siteView && siteView.webContents.navigationHistory.canGoForward()) {
    siteView.webContents.navigationHistory.goForward();
  }
});
ipcMain.on('bn:refresh', () => performRefresh({ isAutoHourly: false }));
ipcMain.on('bn:go-home', () => {
  if (siteView) {
    nextRefreshAt = Date.now() + HOUR_MS;
    siteView.webContents.loadURL(SITE_URL);
  }
});
ipcMain.on('bn:scroll-down', () => {
  if (siteView) {
    siteView.webContents
      .executeJavaScript('window.scrollBy({ top: Math.round(window.innerHeight * 0.78), behavior: "smooth" });')
      .catch(() => {});
  }
});
ipcMain.on('bn:scroll-top', () => {
  if (siteView) {
    siteView.webContents
      .executeJavaScript('window.scrollTo({ top: 0, behavior: "smooth" });')
      .catch(() => {});
  }
});
ipcMain.on('bn:open-external', () => {
  const target = siteView ? siteView.webContents.getURL() || SITE_URL : SITE_URL;
  shell.openExternal(target);
});
ipcMain.on('bn:toggle-top', () => {
  settings.alwaysOnTop = !settings.alwaysOnTop;
  if (mainWindow) mainWindow.setAlwaysOnTop(settings.alwaysOnTop);
  saveSettings();
  rebuildTrayMenu();
  pushUiState();
});
ipcMain.on('bn:toggle-hourly', () => {
  settings.hourlyRefreshEnabled = !settings.hourlyRefreshEnabled;
  if (settings.hourlyRefreshEnabled) nextRefreshAt = Date.now() + HOUR_MS;
  saveSettings();
  rebuildTrayMenu();
  pushUiState();
});
ipcMain.on('bn:toggle-notifications', () => {
  settings.notificationsEnabled = !settings.notificationsEnabled;
  saveSettings();
  rebuildTrayMenu();
  pushUiState();
});

const gotLock = app.requestSingleInstanceLock();
if (!gotLock) {
  app.quit();
} else {
  app.on('second-instance', () => {
    if (mainWindow) {
      if (mainWindow.isMinimized()) mainWindow.restore();
      mainWindow.show();
      mainWindow.focus();
    }
  });

  app.whenReady().then(() => {
    app.setAppUserModelId('lk.breakingnews.desktop');
    createWindow();

    app.on('activate', () => {
      if (BrowserWindow.getAllWindows().length === 0) createWindow();
      else if (mainWindow) mainWindow.show();
    });
  });

  app.on('before-quit', () => {
    isQuitting = true;
  });

  app.on('window-all-closed', () => {
    if (process.platform !== 'darwin') app.quit();
  });
}
