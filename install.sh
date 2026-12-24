#!/usr/bin/env bash
set -euo pipefail

REPO="benilin40-netizen/cinejoy-app"
BASE_URL="https://github.com/${REPO}/releases/latest/download"
TMP_DIR="$(mktemp -d)"
cleanup() { rm -rf "$TMP_DIR"; }
trap cleanup EXIT

OS="$(uname -s)"
echo "Installing CineJoy for ${OS}..."

case "$OS" in
  Darwin)
    ZIP_PATH="${TMP_DIR}/CineJoy-macOS.zip"
    echo "Downloading CineJoy-macOS.zip..."
    curl -fSL "$BASE_URL/CineJoy-macOS.zip" -o "$ZIP_PATH"

    EXTRACT_DIR="${TMP_DIR}/extract"
    mkdir -p "$EXTRACT_DIR"
    ditto -x -k "$ZIP_PATH" "$EXTRACT_DIR"

    APP_SRC="${EXTRACT_DIR}/CineJoy.app"
    if [ ! -d "$APP_SRC" ]; then
      echo "Error: CineJoy.app not found in archive." >&2
      exit 1
    fi

    if [ -w "/Applications" ]; then
      DEST="/Applications/CineJoy.app"
    else
      mkdir -p "$HOME/Applications"
      DEST="$HOME/Applications/CineJoy.app"
    fi

    rm -rf "$DEST"
    ditto "$APP_SRC" "$DEST"
    echo "Installed CineJoy to ${DEST}"
    echo "Note: Since the macOS build is unsigned, right-click CineJoy.app and choose Open on first launch."
    ;;

  Linux)
    if command -v apt-get >/dev/null 2>&1 && command -v dpkg >/dev/null 2>&1 && [ "$(uname -m)" = "x86_64" ]; then
      DEB_PATH="${TMP_DIR}/CineJoy-Linux.deb"
      echo "Downloading CineJoy-Linux.deb..."
      curl -fSL "$BASE_URL/CineJoy-Linux.deb" -o "$DEB_PATH"

      if [ "$(id -u)" -eq 0 ]; then
        apt-get install -y "$DEB_PATH"
      elif command -v sudo >/dev/null 2>&1; then
        sudo apt-get install -y "$DEB_PATH"
      else
        echo "No sudo available; installing AppImage into ~/.local/bin instead."
        mkdir -p "$HOME/.local/bin" "$HOME/.local/share/applications"
        APPIMAGE_DEST="$HOME/.local/bin/CineJoy.AppImage"
        curl -fSL "$BASE_URL/CineJoy-Linux.AppImage" -o "$APPIMAGE_DEST"
        chmod +x "$APPIMAGE_DEST"
        cat > "$HOME/.local/share/applications/cinejoy.desktop" <<EOF
[Desktop Entry]
Name=CineJoy
Comment=Stream. Smile. Repeat.
Exec=${APPIMAGE_DEST}
Terminal=false
Type=Application
Categories=AudioVideo;Video;
EOF
        echo "Installed CineJoy AppImage to ${APPIMAGE_DEST}"
        exit 0
      fi
      echo "CineJoy installed! Launch it from your app menu or run cinejoy-desktop."
    else
      mkdir -p "$HOME/.local/bin" "$HOME/.local/share/applications"
      APPIMAGE_DEST="$HOME/.local/bin/CineJoy.AppImage"
      echo "Downloading CineJoy-Linux.AppImage..."
      curl -fSL "$BASE_URL/CineJoy-Linux.AppImage" -o "$APPIMAGE_DEST"
      chmod +x "$APPIMAGE_DEST"
      cat > "$HOME/.local/share/applications/cinejoy.desktop" <<EOF
[Desktop Entry]
Name=CineJoy
Comment=Stream. Smile. Repeat.
Exec=${APPIMAGE_DEST}
Terminal=false
Type=Application
Categories=AudioVideo;Video;
EOF
      echo "Installed CineJoy AppImage to ${APPIMAGE_DEST}"
      echo "Run it directly or launch CineJoy from your application menu."
    fi
    ;;

  *)
    echo "Unsupported OS: ${OS}" >&2
    echo "Download directly from: https://github.com/${REPO}/releases/latest" >&2
    exit 1
    ;;
esac
