PS Diagram na Linuxu a macOS
============================
(English below.)

Tato složka obsahuje spouštěče pro Linux a macOS. Musí zůstat uvnitř složky
PS Diagram (vedle souboru psdiagram.jar). Celou složku PS Diagram můžete
přesunout kam chcete, např. do Aplikací.


1. Nainstalujte Javu 11 nebo novější
------------------------------------
Na Windows používá PS Diagram vlastní přibalenou Javu (složka jre), na Linuxu
a macOS ji potřebujete nainstalovat sami.

macOS:   stáhněte zdarma Javu z https://adoptium.net/ - jmenuje se tam
         Eclipse Temurin (tlačítko "Download Temurin"; Mac s čipem
         Apple = aarch64, starší Mac s Intelem = x64),
         nebo s Homebrew: brew install --cask temurin
Linux:   Ubuntu, Debian, Mint:  sudo apt install default-jre
         Fedora:                sudo dnf install java-latest-openjdk
         Arch:                  sudo pacman -S jre-openjdk


2. macOS: spuštění
------------------
Dvakrát klikněte na "PS Diagram.command" v této složce. Otevře se okno
Terminálu a po chvíli PS Diagram. Okno Terminálu pak můžete zavřít.

Když ho Mac napoprvé zablokuje ("nelze otevřít" / "Apple nemůže ověřit"):
PS Diagram není podepsaný placeným certifikátem Applu, a proto ho macOS
při prvním spuštění zastaví. Povolíte ho jen jednou:
- macOS 14 Sonoma a starší: klikněte na "PS Diagram.command" pravým
  tlačítkem (nebo s klávesou Control), zvolte Otevřít a v dialogu znovu
  Otevřít.
- macOS 15 Sequoia a novější: v dialogu klikněte na Hotovo, otevřete
  Nastavení systému > Soukromí a zabezpečení, sjeďte úplně dolů, u zprávy
  o PS Diagram.command klikněte na Přesto otevřít, zadejte heslo a znovu
  potvrďte Přesto otevřít.

Náhradní způsob bez blokování: otevřete aplikaci Terminál, napište
java -jar (s mezerou na konci), přetáhněte do okna soubor psdiagram.jar
ze složky PS Diagram a stiskněte Enter.


3. Linux: spuštění
------------------
Otevřete terminál v této složce a jednou spusťte:
    ./install.sh
PS Diagram se tím přidá do nabídky aplikací a soubory .psdiagram se budou
otevírat v PS Diagramu. Nic se neinstaluje mimo vaši domovskou složku
(~/.local/share) a nejsou potřeba práva roota. V případě přesunutí
složky PS Diagram spusťte ./install.sh znovu.

Bez instalace do nabídky:  ./"PS Diagram.sh"  (případně s cestou k diagramu)
Když soubory nejdou spustit (chybí jim právo ke spuštění):
    bash install.sh

Velikost rozhraní se řídí podle škálování systému. Když je PS Diagram
příliš malý nebo velký, změňte ji v Nastavení > Volby > Obecné >
Velikost rozhraní (projeví se po restartu PS Diagramu).


4. Aktualizace a odinstalace
----------------------------
Automatické aktualizace fungují zatím jen na Windows. Novou verzi stáhněte
na https://www.psdiagram.cz/ a nahraďte jí starou složku PS Diagram
(na Linuxu pak spusťte ./install.sh znovu).

Odinstalace: na Linuxu nejdřív ./install.sh --uninstall, pak (na Linuxu
i macOS) smažte složku PS Diagram. Nastavení aplikace je ve složce
~/.psdiagram ve vaší domovské složce.


===========================================================================

PS Diagram on Linux and macOS
=============================

This folder holds the launchers for Linux and macOS. It must stay inside the
PS Diagram folder (next to psdiagram.jar). You can move the whole PS Diagram
folder anywhere you like, e.g. to Applications.


1. Install Java 11 or newer
---------------------------
On Windows, PS Diagram uses its own bundled Java (the jre folder); on Linux
and macOS you need to install Java yourself.

macOS:   download Java for free from https://adoptium.net/ - it is called
         Eclipse Temurin there ("Download Temurin" button; Apple silicon
         Mac = aarch64, older Intel Mac = x64),
         or with Homebrew: brew install --cask temurin
Linux:   Ubuntu, Debian, Mint:  sudo apt install default-jre
         Fedora:                sudo dnf install java-latest-openjdk
         Arch:                  sudo pacman -S jre-openjdk


2. macOS: starting PS Diagram
-----------------------------
Double-click "PS Diagram.command" in this folder. A Terminal window opens,
and PS Diagram follows shortly. You can then close the Terminal window.

If your Mac blocks it the first time ("cannot be opened" / "Apple could not
verify"): PS Diagram is not signed with a paid Apple certificate, so macOS
stops it on the first start. You allow it only once:
- macOS 14 Sonoma and older: right-click (or Control-click)
  "PS Diagram.command", choose Open, and click Open again in the dialog.
- macOS 15 Sequoia and newer: click Done in the dialog, open
  System Settings > Privacy & Security, scroll to the bottom, click
  Open Anyway next to the message about PS Diagram.command, enter your
  password and confirm Open Anyway again.

Fallback without the block: open the Terminal app, type java -jar (with a
space at the end), drag psdiagram.jar from the PS Diagram folder into the
window and press Enter.


3. Linux: starting PS Diagram
-----------------------------
Open a terminal in this folder and run once:
    ./install.sh
This adds PS Diagram to the application menu and makes .psdiagram files open
in PS Diagram. Nothing is installed outside your home folder
(~/.local/share), and no root rights are needed. If you ever move the
PS Diagram folder, run ./install.sh again.

Without the menu entry:  ./"PS Diagram.sh"  (optionally with a flowchart path)
If the files won't run (they lost their execute permission):
    bash install.sh

PS Diagram follows the system's display scaling. If it looks too small or
too large, change it in Settings > Options > General > Interface size
(Nastavení > Volby > Obecné > Velikost rozhraní in the Czech UI; takes
effect after restarting PS Diagram).


4. Updates and uninstalling
---------------------------
Automatic updates work only on Windows so far. Download the new version from
https://www.psdiagram.cz/en and replace the old PS Diagram folder with it
(on Linux, run ./install.sh again afterwards).

Uninstalling: on Linux, first run ./install.sh --uninstall; then (on Linux
and macOS) delete the PS Diagram folder. The app's settings are in the
.psdiagram folder in your home folder.
