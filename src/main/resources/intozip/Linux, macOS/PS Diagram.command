#!/bin/bash
# PS Diagram launcher for macOS. Double-click it in Finder.
# Needs Java 11 or newer (e.g. Temurin from https://adoptium.net/).
# The app folder is one level up from this script.

HERE="$(cd "$(dirname "$0")" && pwd)"
APPDIR="$(cd "$HERE/.." && pwd)"
JAR="$APPDIR/psdiagram.jar"
JAVA_URL="https://adoptium.net/"

# Czech or English messages, by the Mac's language (Finder-launched scripts often get no LANG)
LOCALE_ID="$(defaults read -g AppleLocale 2>/dev/null)"
[ -z "$LOCALE_ID" ] && LOCALE_ID="${LC_ALL:-${LC_MESSAGES:-$LANG}}"
case "$LOCALE_ID" in
    cs*)
        MSG_NO_JAR="Soubor psdiagram.jar nebyl nalezen. Složka „Linux, macOS“ musí zůstat uvnitř složky PS Diagram."
        MSG_NO_JAVA="PS Diagram potřebuje Javu 11 nebo novější, ale žádná nebyla nalezena.\n\nNainstalujte ji (např. Temurin z adoptium.net) a spusťte PS Diagram znovu."
        MSG_OLD_JAVA="PS Diagram potřebuje Javu 11 nebo novější, nalezena byla jen verze %s.\n\nNainstalujte novější Javu (např. Temurin z adoptium.net) a spusťte PS Diagram znovu."
        BTN_CLOSE="Zavřít"
        BTN_DOWNLOAD="Stáhnout Javu"
        MSG_STARTED="PS Diagram se spouští. Toto okno můžete zavřít."
        ;;
    *)
        MSG_NO_JAR="psdiagram.jar was not found. The “Linux, macOS” folder must stay inside the PS Diagram folder."
        MSG_NO_JAVA="PS Diagram needs Java 11 or newer, but none was found.\n\nPlease install it (e.g. Temurin from adoptium.net) and start PS Diagram again."
        MSG_OLD_JAVA="PS Diagram needs Java 11 or newer, but only version %s was found.\n\nPlease install a newer Java (e.g. Temurin from adoptium.net) and start PS Diagram again."
        BTN_CLOSE="Close"
        BTN_DOWNLOAD="Download Java"
        MSG_STARTED="PS Diagram is starting. You can close this window."
        ;;
esac

# Shows a dialog; with a second argument "java" it also offers to open the Java download page.
show_dialog() {
    # escape for an AppleScript string literal: backslashes, quotes, line breaks
    local text
    text="$(printf '%b' "$1")"
    text="${text//\\/\\\\}"
    text="${text//\"/\\\"}"
    text="${text//$'\n'/\\n}"
    if [ "$2" = "java" ]; then
        local answer
        answer="$(osascript -e "display dialog \"$text\" with title \"PS Diagram\" buttons {\"$BTN_CLOSE\", \"$BTN_DOWNLOAD\"} default button 2 with icon caution" 2>/dev/null)"
        case "$answer" in
            *"$BTN_DOWNLOAD"*) open "$JAVA_URL" ;;
        esac
    else
        osascript -e "display dialog \"$text\" with title \"PS Diagram\" buttons {\"$BTN_CLOSE\"} default button 1 with icon stop" >/dev/null 2>&1
    fi
    printf '%b\n' "$1" >&2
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
    show_dialog "$MSG_NO_JAR"
    exit 1
fi

# Candidates: JAVA_HOME, the JDKs macOS knows about, then Homebrew's openjdk (not registered with java_home).
# /usr/bin/java alone is not used: without a JDK it is only a stub that asks to install one.
JAVA=""
OLD_VERSION=""
CANDIDATES=()
[ -n "$JAVA_HOME" ] && CANDIDATES+=("$JAVA_HOME/bin/java")
JH="$(/usr/libexec/java_home -v 11+ 2>/dev/null)" && [ -n "$JH" ] && CANDIDATES+=("$JH/bin/java")
JH_ANY="$(/usr/libexec/java_home 2>/dev/null)" && [ -n "$JH_ANY" ] && CANDIDATES+=("$JH_ANY/bin/java")
CANDIDATES+=("/opt/homebrew/opt/openjdk/bin/java" "/usr/local/opt/openjdk/bin/java")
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
        show_dialog "$(printf "$MSG_OLD_JAVA" "$OLD_VERSION")" java
    else
        show_dialog "$MSG_NO_JAVA" java
    fi
    exit 1
fi

# Start in the background, detached from this Terminal window, so closing the window keeps the app running.
nohup "$JAVA" \
    -Xdock:name="PS Diagram" \
    -Xdock:icon="$HERE/icons/psdiagram-512.png" \
    -Dapple.awt.application.name="PS Diagram" \
    -Dapple.laf.useScreenMenuBar=true \
    -jar "$JAR" "$@" >/dev/null 2>&1 &
echo "$MSG_STARTED"
exit 0
