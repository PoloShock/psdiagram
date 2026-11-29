#!/usr/bin/env bash
# PS Diagram launcher for Linux: ./"PS Diagram.sh" [flowchart file]
# Needs Java 11 or newer. Run ./install.sh once to add PS Diagram to the application menu.
# The app folder is one level up from this script.

HERE="$(cd "$(dirname "$0")" && pwd)"
APPDIR="$(cd "$HERE/.." && pwd)"
JAR="$APPDIR/psdiagram.jar"

case "${LC_ALL:-${LC_MESSAGES:-$LANG}}" in
    cs*)
        MSG_NO_JAR="Soubor psdiagram.jar nebyl nalezen. Složka „Linux, macOS“ musí zůstat uvnitř složky PS Diagram."
        MSG_NO_JAVA="PS Diagram potřebuje Javu 11 nebo novější, ale žádná nebyla nalezena."
        MSG_OLD_JAVA="PS Diagram potřebuje Javu 11 nebo novější, nalezena byla jen verze %s."
        MSG_HOWTO="Nainstalujte ji a spusťte PS Diagram znovu, například:\n  Ubuntu, Debian, Mint:  sudo apt install default-jre\n  Fedora:                sudo dnf install java-latest-openjdk\n  Arch:                  sudo pacman -S jre-openjdk\nnebo Temurin z https://adoptium.net/"
        ;;
    *)
        MSG_NO_JAR="psdiagram.jar was not found. The “Linux, macOS” folder must stay inside the PS Diagram folder."
        MSG_NO_JAVA="PS Diagram needs Java 11 or newer, but none was found."
        MSG_OLD_JAVA="PS Diagram needs Java 11 or newer, but only version %s was found."
        MSG_HOWTO="Please install it and start PS Diagram again, for example:\n  Ubuntu, Debian, Mint:  sudo apt install default-jre\n  Fedora:                sudo dnf install java-latest-openjdk\n  Arch:                  sudo pacman -S jre-openjdk\nor Temurin from https://adoptium.net/"
        ;;
esac

# Prints the message to stderr, and also as a dialog when not started from a terminal (e.g. from the menu).
show_error() {
    local text
    text="$(printf '%b' "$1")"
    printf '%s\n' "$text" >&2
    if [ ! -t 2 ] && [ -n "$DISPLAY$WAYLAND_DISPLAY" ]; then
        if command -v zenity >/dev/null 2>&1; then
            zenity --error --title="PS Diagram" --no-markup --text="$text" >/dev/null 2>&1
        elif command -v kdialog >/dev/null 2>&1; then
            kdialog --title "PS Diagram" --error "$text" >/dev/null 2>&1
        elif command -v xmessage >/dev/null 2>&1; then
            xmessage -center "$text" >/dev/null 2>&1
        fi
    fi
}

# Prints the major version of the given java binary (8 for "1.8.0_392", 21 for "21.0.5"), or nothing.
java_major() {
    local v
    v="$("$1" -version 2>&1 | sed -n 's/.*version "\([^"]*\)".*/\1/p' | head -n 1)"
    case "$v" in
        1.*) v="${v#1.}" ;;
    esac
    v="${v%%[!0-9]*}"
    echo "$v"
}

if [ ! -f "$JAR" ]; then
    show_error "$MSG_NO_JAR"
    exit 1
fi

JAVA=""
OLD_VERSION=""
CANDIDATES=()
[ -n "$JAVA_HOME" ] && CANDIDATES+=("$JAVA_HOME/bin/java")
command -v java >/dev/null 2>&1 && CANDIDATES+=("$(command -v java)")
for c in "${CANDIDATES[@]}"; do
    [ -x "$c" ] || continue
    major="$(java_major "$c")"
    [ -n "$major" ] || continue
    if [ "$major" -ge 11 ]; then
        JAVA="$c"
        break
    fi
    [ -z "$OLD_VERSION" ] && OLD_VERSION="$major"
done

if [ -z "$JAVA" ]; then
    if [ -n "$OLD_VERSION" ]; then
        show_error "$(printf "$MSG_OLD_JAVA" "$OLD_VERSION")\n\n$MSG_HOWTO"
    else
        show_error "$MSG_NO_JAVA\n\n$MSG_HOWTO"
    fi
    exit 1
fi

exec "$JAVA" -jar "$JAR" "$@"
