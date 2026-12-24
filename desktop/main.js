const { app, BrowserWindow, Menu, shell, session, ipcMain, screen } = require('electron');
const path = require('path');
const fs = require('fs');

const CINEJOY_URL = 'https://cinejoy.benilin40.workers.dev/';
const CINEJOY_HOST = new URL(CINEJOY_URL).host;

app.commandLine.appendSwitch('autoplay-policy', 'no-user-gesture-required');
app.commandLine.appendSwitch('enable-features', 'PlatformHEVCDecoderSupport,VaapiVideoDecoder');

let mainWindow = null;
let isMiniPlayer = false;
let normalBounds = { width: 1280, height: 800 };

function stateFilePath() {
  return path.join(app.getPath('userData'), 'window-state.json');
}

function loadWindowState() {
  try {
    const raw = fs.readFileSync(stateFilePath(), 'utf8');
    const data = JSON.parse(raw);
    if (data && typeof data.width === 'number' && typeof data.height === 'number') {
      return data;
    }
  } catch {
    // Ignore missing or unreadable state file.
  }
  return { width: 1280, height: 800 };
}

function saveWindowState(win) {
  if (!win || win.isDestroyed() || isMiniPlayer) return;
  try {
    const bounds = win.getNormalBounds();
    fs.writeFileSync(
      stateFilePath(),
      JSON.stringify({ ...bounds, isMaximized: win.isMaximized() }),
      'utf8'
    );
  } catch {
    // Best-effort state persistence.
  }
}

function toggleMiniPlayer() {
  if (!mainWindow || mainWindow.isDestroyed()) return false;

  if (mainWindow.isFullScreen()) {
    mainWindow.setFullScreen(false);
  }

  if (!isMiniPlayer) {
    normalBounds = mainWindow.getNormalBounds();
    isMiniPlayer = true;
    const display = screen.getDisplayMatching(normalBounds).workArea;
    const miniW = 480;
    const miniH = 270;
    mainWindow.setAlwaysOnTop(true, 'floating');
    mainWindow.setMinimumSize(320, 180);
    mainWindow.setAspectRatio(16 / 9);
    mainWindow.setBounds({
      x: display.x + display.width - miniW - 24,
      y: display.y + display.height - miniH - 24,
      width: miniW,
      height: miniH,
    });
    mainWindow.setMenuBarVisibility(false);
  } else {
    isMiniPlayer = false;
    mainWindow.setAspectRatio(0);
    mainWindow.setAlwaysOnTop(false);
    mainWindow.setMinimumSize(640, 400);
    mainWindow.setBounds(normalBounds);
    mainWindow.setMenuBarVisibility(true);
  }
  return isMiniPlayer;
}

function buildMenu() {
  const isMac = process.platform === 'darwin';
  const template = [
    ...(isMac
      ? [{
          label: app.name,
          submenu: [
            { role: 'about' },
            { type: 'separator' },
            { role: 'hide' },
            { role: 'hideOthers' },
            { role: 'unhide' },
            { type: 'separator' },
            { role: 'quit' },
          ],
        }]
      : []),
    {
      label: 'Navigate',
      submenu: [
        {
          label: 'Home',
          accelerator: 'CmdOrCtrl+Shift+H',
          click: () => mainWindow && mainWindow.loadURL(CINEJOY_URL),
        },
        {
          label: 'Back',
          accelerator: isMac ? 'Cmd+[' : 'Alt+Left',
          click: () => {
            if (mainWindow && mainWindow.webContents.canGoBack()) {
              mainWindow.webContents.goBack();
            }
          },
        },
        {
          label: 'Forward',
          accelerator: isMac ? 'Cmd+]' : 'Alt+Right',
          click: () => {
            if (mainWindow && mainWindow.webContents.canGoForward()) {
              mainWindow.webContents.goForward();
            }
          },
        },
        { type: 'separator' },
        { role: 'reload' },
        { role: 'forceReload' },
        ...(isMac ? [] : [{ type: 'separator' }, { role: 'quit' }]),
      ],
    },
    {
      label: 'View',
      submenu: [
        {
          label: 'Picture-in-Picture Mini Mode',
          accelerator: 'CmdOrCtrl+Shift+P',
          click: () => toggleMiniPlayer(),
        },
        { role: 'togglefullscreen' },
        { type: 'separator' },
        { role: 'resetZoom' },
        { role: 'zoomIn' },
        { role: 'zoomOut' },
        { type: 'separator' },
        { role: 'toggleDevTools' },
      ],
    },
  ];
  Menu.setApplicationMenu(Menu.buildFromTemplate(template));
}

function createWindow() {
  const saved = loadWindowState();
  normalBounds = {
    width: Math.max(saved.width || 1280, 640),
    height: Math.max(saved.height || 800, 400),
  };
  if (Number.isFinite(saved.x) && Number.isFinite(saved.y)) {
    normalBounds.x = saved.x;
    normalBounds.y = saved.y;
  }

  mainWindow = new BrowserWindow({
    ...normalBounds,
    minWidth: 640,
    minHeight: 400,
    backgroundColor: '#0b0b0f',
    title: 'CineJoy',
    icon: path.join(__dirname, 'build', 'icon.png'),
    autoHideMenuBar: true,
    show: false,
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
      backgroundThrottling: false,
      spellcheck: false,
    },
  });

  if (saved.isMaximized) {
    mainWindow.maximize();
  }

  mainWindow.once('ready-to-show', () => {
    mainWindow.show();
  });

  mainWindow.on('close', () => saveWindowState(mainWindow));
  mainWindow.on('closed', () => {
    mainWindow = null;
  });

  mainWindow.on('enter-html-full-screen', () => {
    if (mainWindow && !mainWindow.isFullScreen()) {
      mainWindow.setFullScreen(true);
    }
  });

  mainWindow.on('leave-html-full-screen', () => {
    if (mainWindow && mainWindow.isFullScreen()) {
      mainWindow.setFullScreen(false);
    }
  });

  mainWindow.webContents.setWindowOpenHandler(({ url }) => {
    try {
      const parsed = new URL(url);
      if (parsed.protocol === 'https:' || parsed.protocol === 'http:') {
        if (parsed.host === CINEJOY_HOST) {
          mainWindow.loadURL(url);
        } else {
          shell.openExternal(url);
        }
      }
    } catch {
      // Ignore invalid URLs.
    }
    return { action: 'deny' };
  });

  mainWindow.webContents.on('did-fail-load', (_event, errorCode, _desc, validatedURL, isMainFrame) => {
    // Ignore aborted navigations (-3) and subframe errors.
    if (!isMainFrame || errorCode === -3) return;
    if (validatedURL && validatedURL.startsWith('file:')) return;
    mainWindow.loadFile(path.join(__dirname, 'offline.html'));
  });

  mainWindow.loadURL(CINEJOY_URL);
}

app.whenReady().then(() => {
  const allowedPermissions = new Set([
    'fullscreen',
    'media',
    'mediaKeySystem',
    'picture-in-picture',
  ]);
  session.defaultSession.setPermissionRequestHandler((_wc, permission, callback) => {
    callback(allowedPermissions.has(permission));
  });

  ipcMain.handle('cinejoy:toggle-mini-player', () => toggleMiniPlayer());
  ipcMain.handle('cinejoy:is-mini-player', () => isMiniPlayer);
  ipcMain.handle('cinejoy:retry-load', () => {
    if (mainWindow && !mainWindow.isDestroyed()) {
      mainWindow.loadURL(CINEJOY_URL);
    }
  });

  buildMenu();
  createWindow();

  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) {
      createWindow();
    }
  });
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') {
    app.quit();
  }
});
