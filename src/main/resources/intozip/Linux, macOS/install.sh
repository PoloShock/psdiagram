#!/usr/bin/env bash
# Adds PS Diagram to the application menu of the current user and opens *.psdiagram files with it.
#   ./install.sh               install (if the PS Diagram folder is ever moved, run it again)
#   ./install.sh --uninstall   remove the menu entry, the file type and the icon
# No root rights needed: everything goes to ~/.local/share.

set -e

HERE="$(cd "$(dirname "$0")" && pwd)"
LAUNCHER="$HERE/PS Diagram.sh"
DATA="${XDG_DATA_HOME:-$HOME/.local/share}"
DESKTOP_FILE="$DATA/applications/psdiagram.desktop"
MIME_FILE="$DATA/mime/packages/psdiagram.xml"
ICON_SIZES="16 24 32 48 64 96 128 256 512"   # icons/psdiagram-<size>.png, made by tools/icon/build_icons.py
MIME_TYPE="application/x-psdiagram"

case "${LC_ALL:-${LC_MESSAGES:-$LANG}}" in
    cs*)
        MSG_NO_LAUNCHER="Soubor „PS Diagram.sh“ nebyl nalezen vedle install.sh."
        MSG_INSTALLED="PS Diagram je v nabídce aplikací (u některých prostředí až po odhlášení a přihlášení).\nSoubory .psdiagram se otevírají v PS Diagramu.\nV případě přesunutí složky PS Diagram spusťte install.sh znovu."
        MSG_REMOVED="PS Diagram byl odebrán z nabídky aplikací. Složku PS Diagram můžete smazat."
        ;;
    *)
        MSG_NO_LAUNCHER="“PS Diagram.sh” was not found next to install.sh."
        MSG_INSTALLED="PS Diagram is in the application menu (some desktops show it only after logging out and in).\n.psdiagram files open in PS Diagram.\nIf you ever move the PS Diagram folder, run install.sh again."
        MSG_REMOVED="PS Diagram was removed from the application menu. You can delete the PS Diagram folder."
        ;;
esac

# Refreshes the desktop databases; each tool is optional.
refresh() {
    if command -v update-mime-database >/dev/null 2>&1; then
        update-mime-database "$DATA/mime" >/dev/null 2>&1 || true
    fi
    if command -v update-desktop-database >/dev/null 2>&1; then
        update-desktop-database "$DATA/applications" >/dev/null 2>&1 || true
    fi
    if command -v gtk-update-icon-cache >/dev/null 2>&1 && [ -f "$DATA/icons/hicolor/index.theme" ]; then
        gtk-update-icon-cache -q -t "$DATA/icons/hicolor" >/dev/null 2>&1 || true
    fi
}

if [ "$1" = "--uninstall" ]; then
    rm -f "$DESKTOP_FILE" "$MIME_FILE"
    for size in $ICON_SIZES; do
        rm -f "$DATA/icons/hicolor/${size}x${size}/apps/psdiagram.png"
    done
    refresh
    printf '%b\n' "$MSG_REMOVED"
    exit 0
fi

if [ ! -f "$LAUNCHER" ]; then
    printf '%b\n' "$MSG_NO_LAUNCHER" >&2
    exit 1
fi
chmod +x "$LAUNCHER" 2>/dev/null || true

# The launcher path as one quoted Exec argument (Desktop Entry spec): inside the quotes " ` $ \ get a backslash,
# then the whole value is escaped once more (\ -> \\), and % becomes %%.
exec_arg="$LAUNCHER"
exec_arg="${exec_arg//\\/\\\\}"
exec_arg="${exec_arg//\"/\\\"}"
exec_arg="${exec_arg//\`/\\\`}"
exec_arg="${exec_arg//\$/\\\$}"
exec_arg="${exec_arg//\\/\\\\}"
exec_arg="${exec_arg//%/%%}"

mkdir -p "$DATA/applications" "$DATA/mime/packages"
for size in $ICON_SIZES; do
    mkdir -p "$DATA/icons/hicolor/${size}x${size}/apps"
    cp "$HERE/icons/psdiagram-$size.png" "$DATA/icons/hicolor/${size}x${size}/apps/psdiagram.png"
done

cat > "$MIME_FILE" <<'EOF'
<?xml version="1.0" encoding="UTF-8"?>
<mime-info xmlns="http://www.freedesktop.org/standards/shared-mime-info">
  <mime-type type="application/x-psdiagram">
    <comment>PS Diagram flowchart</comment>
    <comment xml:lang="cs">Vývojový diagram PS Diagram</comment>
    <sub-class-of type="application/xml"/>
    <icon name="psdiagram"/>
    <glob pattern="*.psdiagram"/>
  </mime-type>
</mime-info>
EOF

cat > "$DESKTOP_FILE" <<EOF
[Desktop Entry]
Type=Application
Version=1.0
Name=PS Diagram
Comment=Draw, animate and debug flowcharts
Comment[cs]=Tvorba, animace a ladění vývojových diagramů
Exec="$exec_arg" %f
Icon=psdiagram
Terminal=false
Categories=Education;ComputerScience;
MimeType=$MIME_TYPE;
StartupWMClass=cz-miroslavbartyzal-psdiagram-app-Main
EOF

refresh
if command -v xdg-mime >/dev/null 2>&1; then
    xdg-mime default psdiagram.desktop "$MIME_TYPE" >/dev/null 2>&1 || true
fi

printf '%b\n' "$MSG_INSTALLED"
