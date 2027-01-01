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
let selectedLang = 'si';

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

function getTrayIcon() {
  const icon = getAppIcon();
  if (process.platform === 'darwin') {
    return icon.resize({ width: 18, height: 18 });
  }
  return icon;
}

function setupAppMenu() {
  if (process.platform !== 'darwin') return;
  const menu = Menu.buildFromTemplate([
    {
      label: app.name,
      submenu: [
        { role: 'about' },
        { type: 'separator' },
        {
          label: 'Refresh Now',
          accelerator: 'Cmd+R',
          click: () => performRefresh({ isAutoHourly: false })
        },
        { type: 'separator' },
        { role: 'hide' },
        { role: 'hideOthers' },
        { role: 'unhide' },
        { type: 'separator' },
        {
          label: 'Quit BreakingNews.lk',
          accelerator: 'Cmd+Q',
          click: () => {
            isQuitting = true;
            app.quit();
          }
        }
      ]
    },
    {
      label: 'Edit',
      submenu: [
        { role: 'undo' },
        { role: 'redo' },
        { type: 'separator' },
        { role: 'cut' },
        { role: 'copy' },
        { role: 'paste' },
        { role: 'selectAll' }
      ]
    },
    {
      label: 'View',
      submenu: [
        { role: 'resetZoom' },
        { role: 'zoomIn' },
        { role: 'zoomOut' },
        { type: 'separator' },
        { role: 'togglefullscreen' }
      ]
    },
    {
      label: 'Window',
      submenu: [
        { role: 'minimize' },
        { role: 'zoom' },
        { role: 'close' }
      ]
    }
  ]);
  Menu.setApplicationMenu(menu);
}

function isBreakingNewsHost(rawUrl) {
  try {
    const parsed = new URL(rawUrl);
    return parsed.hostname === 'breakingnews.lk' || parsed.hostname.endsWith('.breakingnews.lk');
  } catch (_) {
    return false;
  }
}

function isInAppAllowedHost(rawUrl) {
  try {
    const host = new URL(rawUrl).hostname.toLowerCase();
    return (
      host === 'breakingnews.lk' ||
      host.endsWith('.breakingnews.lk') ||
      /^translate\.google(\.[a-z]{2,3}){1,2}$/.test(host) ||
      host.endsWith('.translate.google.com') ||
      host.endsWith('.translate.goog') ||
      host === 'translate.googleapis.com' ||
      host === 'translate-pa.googleapis.com' ||
      host === 'gtranslate.io' ||
      host.endsWith('.gtranslate.io') ||
      host === 'gtranslate.net' ||
      host.endsWith('.gtranslate.net') ||
      host === 'weglot.com' ||
      host.endsWith('.weglot.com')
    );
  } catch (_) {
    return false;
  }
}

function buildTranslatedUrl(currentUrl, lang) {
  const base = currentUrl && /^https?:\/\//i.test(currentUrl) ? currentUrl : SITE_URL;
  try {
    const parsed = new URL(base);
    const params = new URLSearchParams(parsed.search);
    for (const key of Array.from(params.keys())) {
      if (key.startsWith('_x_tr_')) params.delete(key);
    }
    if (lang === 'si') {
      const qs = params.toString();
      return `https://breakingnews.lk${parsed.pathname || '/'}${qs ? `?${qs}` : ''}`;
    }
    params.set('_x_tr_sl', 'si');
    params.set('_x_tr_tl', lang);
    params.set('_x_tr_hl', lang);
    params.set('_x_tr_pto', 'wapp');
    return `https://breakingnews-lk.translate.goog${parsed.pathname || '/'}?${params.toString()}`;
  } catch (_) {
    if (lang === 'si') return SITE_URL;
    return `https://breakingnews-lk.translate.goog/?_x_tr_sl=si&_x_tr_tl=${lang}&_x_tr_hl=${lang}&_x_tr_pto=wapp`;
  }
}

function buildCleanUserAgent(rawUa) {
  if (!rawUa) return '';
  return rawUa
    .replace(/\sElectron\/[^\s]+/gi, '')
    .replace(/\sbreakingnews-lk-desktop\/[^\s]+/gi, '')
    .trim();
}

function escapeHtml(text) {
  return String(text || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function showLoadErrorPage(wc, title, detail) {
  if (!wc || wc.isDestroyed()) return;
  const html = `<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>BreakingNews.lk — Connection Issue</title>
<style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body {
    background: #0A0A0A;
    color: #FFFFFF;
    font-family: "Segoe UI", system-ui, -apple-system, sans-serif;
    min-height: 100vh;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 24px;
  }
  .card {
    max-width: 460px;
    width: 100%;
    background: #161616;
    border: 2px solid #E02204;
    border-radius: 14px;
    padding: 28px;
    text-align: center;
  }
  .badge {
    display: inline-block;
    background: #E02204;
    color: #FFFFFF;
    font-weight: 800;
    font-size: 11px;
    letter-spacing: 1px;
    padding: 5px 12px;
    border-radius: 999px;
    margin-bottom: 14px;
  }
  h1 { font-size: 21px; margin-bottom: 10px; }
  p { color: #CFCFCF; font-size: 14px; line-height: 1.5; margin-bottom: 20px; word-break: break-word; }
  .actions { display: flex; gap: 10px; justify-content: center; flex-wrap: wrap; }
  button {
    border: none;
    border-radius: 8px;
    padding: 11px 20px;
    font-size: 13px;
    font-weight: 700;
    cursor: pointer;
  }
  .primary { background: #E02204; color: #FFFFFF; }
  .secondary { background: #262626; color: #FFFFFF; border: 1px solid #3D3D3D; }
</style>
</head>
<body>
  <div class="card">
    <div class="badge">BREAKINGNEWS.LK</div>
    <h1>${escapeHtml(title)}</h1>
    <p>${escapeHtml(detail)}</p>
    <div class="actions">
      <button class="primary" onclick="window.location.href='${SITE_URL}'">Try Again</button>
    </div>
    <p style="margin-top:14px;margin-bottom:0;font-size:12px;color:#999;">Tip: you can also click &#8599; at the top right to open breakingnews.lk in your browser.</p>
  </div>
</body>
</html>`;
  wc.loadURL(`data:text/html;charset=utf-8,${encodeURIComponent(html)}`).catch(() => {});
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
    selectedLang,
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
      label: 'Reset Cache & Reload',
      click: async () => {
        if (!siteView || siteView.webContents.isDestroyed()) return;
        try {
          await siteView.webContents.session.clearCache();
          await siteView.webContents.session.clearStorageData({ storages: ['serviceworkers', 'cachestorage'] });
        } catch (_) {}
        nextRefreshAt = Date.now() + HOUR_MS;
        siteView.webContents.loadURL(SITE_URL).catch(() => {});
      }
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
  siteView.setBackgroundColor('#0A0A0A');

  mainWindow.contentView.addChildView(siteView);
  layoutSiteView();

  const wc = siteView.webContents;
  const cleanUa = buildCleanUserAgent(wc.getUserAgent());
  if (cleanUa) {
    wc.setUserAgent(cleanUa);
    persistentSession.setUserAgent(cleanUa);
  }

  wc.setWindowOpenHandler(({ url }) => {
    if (isInAppAllowedHost(url)) {
      wc.loadURL(url);
    } else if (url.startsWith('http://') || url.startsWith('https://')) {
      shell.openExternal(url);
    }
    return { action: 'deny' };
  });

  wc.on('will-navigate', (event, url) => {
    if (!isInAppAllowedHost(url) && (url.startsWith('http://') || url.startsWith('https://'))) {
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

  wc.on('did-fail-load', (_event, errorCode, errorDescription, validatedURL, isMainFrame) => {
    // Ignore benign ERR_ABORTED (-3) caused by redirects or clicking another link
    if (!isMainFrame || errorCode === -3) return;
    if (String(validatedURL || '').startsWith('data:text/html')) return;
    isLoading = false;
    pushUiState();
    showLoadErrorPage(
      wc,
      'Could not load breakingnews.lk',
      `Please check your internet connection or firewall and click Try Again. (${errorDescription || 'Network error'} / code ${errorCode})`
    );
  });

  wc.on('render-process-gone', (_event, details) => {
    isLoading = false;
    pushUiState();
    if (details && details.reason !== 'clean-exit') {
      showLoadErrorPage(
        wc,
        'Page stopped unexpectedly',
        `The viewer process exited (${details.reason}). Click Try Again to reload breakingnews.lk.`
      );
    }
  });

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
    const mod = input.control || input.meta;
    if (input.key === 'F5' || (mod && input.key.toLowerCase() === 'r')) {
      event.preventDefault();
      performRefresh();
    } else if (((input.alt && input.key === 'ArrowLeft') || (input.meta && input.key === '[')) && wc.navigationHistory.canGoBack()) {
      event.preventDefault();
      wc.navigationHistory.goBack();
    } else if (((input.alt && input.key === 'ArrowRight') || (input.meta && input.key === ']')) && wc.navigationHistory.canGoForward()) {
      event.preventDefault();
      wc.navigationHistory.goForward();
    } else if (mod && (input.key === 'Home' || (process.platform === 'darwin' && input.key === 'ArrowUp'))) {
      event.preventDefault();
      wc.executeJavaScript('window.scrollTo({ top: 0, behavior: "smooth" });').catch(() => {});
    }
  });

  wc.loadURL(SITE_URL).catch(() => {});

  const scheduleRelayout = () => {
    layoutSiteView();
    setTimeout(layoutSiteView, 60);
  };

  mainWindow.on('ready-to-show', scheduleRelayout);
  mainWindow.on('show', scheduleRelayout);
  mainWindow.on('maximize', scheduleRelayout);
  mainWindow.on('unmaximize', scheduleRelayout);
  mainWindow.on('restore', scheduleRelayout);
  mainWindow.on('enter-full-screen', scheduleRelayout);
  mainWindow.on('leave-full-screen', scheduleRelayout);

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
    tray = new Tray(getTrayIcon());
    tray.setToolTip('BreakingNews.lk — Hourly Auto-Refresh');
    tray.on('double-click', () => {
      if (mainWindow) {
        mainWindow.show();
        mainWindow.focus();
      }
    });
    if (process.platform === 'darwin') {
      tray.on('click', () => {
        if (mainWindow) {
          mainWindow.show();
          mainWindow.focus();
        }
      });
    }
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
    siteView.webContents.loadURL(buildTranslatedUrl(SITE_URL, selectedLang));
  }
});
ipcMain.on('bn:set-lang', (_event, lang) => {
  if (!['si', 'en', 'ta'].includes(lang)) return;
  selectedLang = lang;
  if (siteView && !siteView.webContents.isDestroyed()) {
    nextRefreshAt = Date.now() + HOUR_MS;
    isLoading = true;
    pushUiState();
    const target = buildTranslatedUrl(siteView.webContents.getURL(), lang);
    siteView.webContents.loadURL(target).catch(() => {});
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
    if (process.platform === 'win32') {
      app.setAppUserModelId('lk.breakingnews.desktop');
    }
    setupAppMenu();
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
