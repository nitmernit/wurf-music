#!/bin/bash
# Instala Wurf en el menú de aplicaciones y en el escritorio de Linux Mint.
set -e

SRC="$(cd "$(dirname "$0")" && pwd)"
DEST="$HOME/.local/opt/wurf"
ICONDIR="$HOME/.local/share/icons/hicolor/256x256/apps"
APPDIR="$HOME/.local/share/applications"
DESKTOP_DIR="$(xdg-user-dir DESKTOP 2>/dev/null || echo "$HOME/Escritorio")"

mkdir -p "$DEST" "$ICONDIR" "$APPDIR"
cp "$SRC/core.py" "$SRC/ui.py" "$SRC/wurf.py" "$DEST"/
rm -rf "$DEST/assets"
cp -r "$SRC/assets" "$DEST/assets"
cp "$SRC/assets/wurf_icon_256.png" "$ICONDIR/wurf.png"

sed "s|@EXEC@|/usr/bin/python3 \"$DEST/wurf.py\"|" "$SRC/wurf.desktop" > "$APPDIR/wurf.desktop"
chmod +x "$DEST/wurf.py" "$APPDIR/wurf.desktop"

if [ -d "$DESKTOP_DIR" ]; then
    cp "$APPDIR/wurf.desktop" "$DESKTOP_DIR/Wurf.desktop"
    chmod +x "$DESKTOP_DIR/Wurf.desktop"
    gio set "$DESKTOP_DIR/Wurf.desktop" metadata::trusted true 2>/dev/null || true
fi

update-desktop-database "$APPDIR" 2>/dev/null || true
gtk-update-icon-cache -f "$HOME/.local/share/icons/hicolor" 2>/dev/null || true

echo "Wurf instalado."
echo "  App:      $APPDIR/wurf.desktop"
echo "  Código:   $DEST"
echo "  Acceso:   menú de aplicaciones y $DESKTOP_DIR/Wurf.desktop"
