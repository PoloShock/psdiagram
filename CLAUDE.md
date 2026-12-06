# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

PS Diagram is a Czech and English desktop app (Java 11 / Swing) for drawing, animating and debugging flowcharts, with conversion between
flowcharts and Pascal / Java source code. Development is trunk-based on `master` (protected), and releases are tags `X.Y.Z` on `master`.
The website and update server live in the sibling repo `../ps-diagram-web` (see `../CLAUDE.md`).

## Build & test

```
mvn -B clean package                      # default profile = "development"
mvn -B test -Dtest=PSDToJavaScriptTest    # single test class
mvn -B test -Dtest=PSDToJavaScriptTest#methodName
```
Maven comes from the Maven Wrapper (`mvnw` / `mvnw.cmd`, pinned to 3.9.16 with a SHA-256). On the dev PC, `mvn` means
`..\tools\bin\mvn.cmd` (JDK 11 + the repo's `mvnw.cmd`; see `../CLAUDE.md`). Elsewhere, use `./mvnw` with a JDK 11
and `unzip` (without `unzip`, `mvnw` fetches the `.tar.gz`, which fails the SHA-256 pinned for the `.zip`).

Notes:
- CI (`.github/workflows/build.yml`) runs `./mvnw -B clean package` on Java 11 for pushes and PRs to `master`.
- Release-only checks live in the `release` profile, and the default build doesn't run them:
  - the `versions-maven-plugin` update reports (run them manually with e.g. `mvn versions:display-dependency-updates`)
  - the versioninfo tests (`XMLtoHTMLConversionTest`, `CurrentCondenserParseTest`). They run only when the system property
    `build.versioninfo` is set, which the release profile does via surefire. The `...Global` tests read
    `$PSD_DATA_DIR + "versioninfo.xml"` (the env var must end with `/`).
- If tests fail with `NoClassDefFoundError` for classes that exist, the IDE probably rebuilt `target/` during the run. Rerun.
- `application.properties` is the only Maven-filtered resource (version, build number, profile, server URL for
  `SettingsHolder`). The plain resource copy must keep excluding it, or the unfiltered copy overwrites the filtered one
  (it did with `maven-resources-plugin` 3.4.0, which is now pinned). `ApplicationPropertiesTest` guards this.

The default build produces only a thin `target/psdiagram-<ver>.jar` with no Main-Class. To run the app:
```
mvn -B -q dependency:build-classpath -Dmdep.outputFile=cp.txt
java -cp "target/psdiagram-<ver>.jar;$(Get-Content cp.txt)" cz.miroslavbartyzal.psdiagram.app.Main   # PowerShell
```
(On Linux, use `:` as the separator and `$(cat cp.txt)`.)
At startup `MainWindow` pings the server (`network/LaunchPing`, on a background thread, once per JVM). Development builds
use `http://localhost` (pom property `psdiagram.web.url`; only the release profile sets `http://www.psdiagram.cz`), so
they don't count in the web statistics. Without a local server this logs a handled `ConnectException`, which is harmless.
To test against a local web server, run the dev build with `-Duser.home=<temp dir>` so the real `~/.psdiagram` stays
untouched.

### Launch ping and usage statistics
- The request is a GET with `Accept: Date` and the User-Agent `psdiagram-<ver>(<build>)`, which the server's
  `PSDWicketFilter` and the monthly report recognise as a launch. It carries one more header, `psdiagram-info`:
  URL-encoded `k=v&...`, schema `v=1`. The keys are listed in `LaunchPing`/`UsageStats`, the web's `logger/PsdInfo` whitelists (launch and usage) and the report;
  keep the three in sync.
- Content: a random install ID (`installId` in `settings.xml`), the computer-name hash (first 10 hex chars of
  SHA-1 of the lower-case name, the same as the server and the report), OS/Java/locale/screen (`arch`/`jvm` are the
  JVM's; `osarch` is Windows' own architecture, `amd64`/`x86`/`arm64`, for deciding on a 64-bit JRE), `first=1` (no
  `settings.xml` yet), `upd=<previous version>` (`lastRunVersion`; `old` = previous version unknown), `file=1` (started with a
  diagram), `usage=off` (the user turned the usage statistics off), `lang` (the UI language, `cs`/`en`; `loc` stays
  the system locale) and `langset=1` (the user chose the language in the app). The launch ping always carries these
  fields.
- Usage counters (`global/UsageStats`): counts of actions only. A session's counts are added to
  `~/.psdiagram/usage.properties` on exit (under a file lock, since several instances can run) and sent right away to
  their own endpoint **`POST /usage`** (form body `v=1&id=…&u_…`; `LaunchPing.sendUsageOnClose`: the windows are hidden
  first, then `System.exit` after the request: it waits for a running launch-thread send (≤ 5 s + 5 s), then 3 s + 3 s
  timeouts; DNS isn't covered by them). Each send takes the counts out of the file first (`UsageStats.claimStored`)
  under one `sendLock`, so two instances never send the same counts; unless the server answers 200 **with**
  `psdiagram-usage: ok`, they go back (`restore`) and are POSTed after the next launch ping. Exit (also the updater's,
  via `LaunchPing.awaitIdle`) never cuts a send short. An opt-out reaches other instances that are already running only at
  their next launch (their current session is still sent once, at their close). The launch ping
  itself carries no counters (user's decision 2026-11-30: separate endpoints for launches and usage). Counted: saves, Pascal/Java import and export, image
  and PDF export, minutes and sessions, animation runs (`u_anim`, one per switch into animation mode), and per run
  (each at most once per run, buttons and keyboard shortcuts only, not the automatic `globalPause`): Play, Pause, step
  forward/back, fast forward ("rychlý průchod"), Stop, breakpoint set/removed (`u_play`, `u_pause`, `u_next`,
  `u_prev`, `u_ffwd`, `u_stop`, `u_bp`; user's choice 2026-11-30: per-run, not raw presses, so the report can show
  "% of runs").
- Opt-out: Settings → Obecné → "Odesílat statistiky používání" (`sendUsageStats`, default on; user's decision: no
  other notices). It covers the usage counters only (user's decision 2026-12-05): off = nothing is counted, nothing goes
  to `POST /usage`, turning it off deletes the stored counts, and the launch ping adds `usage=off`. The launch ping
  with its fields is sent either way. The install ID and the computer hash are pseudonymous, so the UI doesn't call the
  statistics "anonymní" (anonymous).

### Release profile (`-P release`): Windows only
It builds the shaded `-with_dependencies` jar with Main-Class and Build-Number (`buildnumber-maven-plugin` increments
`buildNumber.properties`). Using `versioninfo-maven-plugin` (the author's own plugin), it merges the release notes from the pom
into `$PSD_DATA_DIR/versioninfo.xml` (Czech, execution `release-notes-cs`) and `$PSD_DATA_DIR/versioninfo_en.xml` (English,
execution `release-notes-en`; the plugin starts the file when it doesn't exist yet). Antrun then packages
`target/PSD_DATA/` from these parts:
- `PS_Diagram_<ver>.zip`, which bundles the JRE given by `-Dpsd.jre.dir=<unpacked JRE>` (the build fails without it),
  plus the launcher `tools/launcher/dist/PS Diagram.exe`. The bundled JRE is a 32-bit Java 11 (so it also runs on 32-bit
  Windows); since Temurin has no 32-bit Windows builds after 11.0.29, it is Azul Zulu (pinned on the dev PC, see
  `../CLAUDE.md`)
- the Linux/macOS launchers in the zip subfolder `Linux, macOS/` (source `src/main/resources/intozip/Linux, macOS/`):
  `PS Diagram.command` (macOS, Finder double-click), `PS Diagram.sh` (Linux), `install.sh` (Linux menu entry + `.psdiagram`
  file type in `~/.local/share`, `--uninstall`), `README.txt` (Czech + English steps, incl. Gatekeeper), plus
  `icons/psdiagram-<n>.png` (16–512 px, the same app icon as `PS Diagram.exe`; made by `tools/icon/build_icons.py`).
  `install.sh` puts each size into `hicolor/<n>x<n>/apps`, and the macOS launcher uses the 512 px one as the Dock
  icon. `img/icon_*.png` is a different, older icon used only as the window
  icon (`MainWindow.setIconImages`). These users install Java 11+ themselves (the app also runs
  on 17/21/25, checked 2026-11-29). The scripts pick Czech or English messages by system locale. Keep them LF
  (`.gitattributes`) and executable in git (`git update-index --chmod=+x`). The release `<zip>` stores them with
  `filemode="755"` using nested `<include name>`, because Ant's `includes` attribute would split the folder name at the comma.
  The folder name is language-neutral on purpose (planned English translation): don't rename it, since the updater never
  deletes old folders. The Windows updater also delivers this folder (harmless).
- `PSD-update_<ver>.zip`, which contains `psdiagram.updater` from the local Maven repo (built from `../ps-diagram-updater`, which must be `mvn install`ed with the same version)
- the user manual PDF

Before a release build, `mvn -B -f tools install` the plugins (see "Build tools" below) and `mvn install` the updater. The
release notes for the next version are edited in the two `versioninfo-maven-plugin` executions in `pom.xml` (Czech and
English HTML, the same content), written only at release time. The user writes the Czech notes; Claude translates them
into the English ones in the tone of the existing `versioninfo_en.xml` (the full history since 1.1.8, approved by the
user): natural English rather than a literal translation, first person and informal, smileys kept, fixes as a short
description of the problem, UI names as the English UI shows them, dates like "10 July 2015", "Roman S." rather than
"pan Ing. Roman S.". Show the user the English notes next to the Czech ones before the build. The update dialog and the
web's `/changelog` render them as HTML, so write a literal `<` as `&amp;lt;` (in the notes files `&lt;`, e.g.
`'&lt;konec řádku&gt;'`), or use "↔" rather than "&lt;-&gt;". The app asks for `/versioninfo?since=<ver>&lang=<UI
language>`; the web answers with `versioninfo_en.xml` for `lang=en` only when its newest version is the Czech file's
newest one, otherwise with the Czech notes. The section headings come from the bundles (`update.notes.*`, parameters of
`psdiagram_changes.xsl`). On the dev PC the whole release (build, local rehearsal, publishing) is scripted:
see `../RELEASING.md`.

## Build tools (`tools/`)
Separate builds, not modules of the root pom, so the default build ignores them. They were imported in 2026-11 from the
author's old plain folders (no earlier git history).
- `versioninfo-maven-plugin` (1.2) and `directoryfootprint-maven-plugin` (1.3): the author's own Maven plugins used by the
  release profile. `mvn -B -f tools install` builds both and installs them into `~/.m2`. CI builds them too.
  `versioninfo-maven-plugin` has its own copy of the `ChangesCondenser` JAXB classes, which must stay compatible with
  `update/` here and with the web repo.
- `splash/`: the splash screen design (2013, Photoshop; the PSD is in the git history). `render_splash.py` draws
  the design at any scale and writes `src/main/resources/img/splash*.png` (100–400 %: `splash.png`, `@125pct`,
  `@150pct`, `@175pct`, `@2x`, `@225pct`, `@250pct`, `@3x`, `@350pct`, `@4x`), one set per language (user's
  decision 2026-12-06): `splash*.png` says "loading..." and is the jar's `SplashScreen-Image`, so every start
  through `java -jar` (Linux/macOS, the javaw fallback) and every UI language without its own set shows it;
  `splash_cs*.png` says "nahrávám...", for `PS Diagram.exe` to show in the Czech UI. The script carries the design as
  values (card, drop shadow fitted to Photoshop's 100 % export at 380×249 px, Segoe UI text from the PSD's text
  layers); its docstring has them. All the images come from the script, 100 % included (user's choice 2026-12-05: smooth text, close to the Photoshop export). Run it on Windows (Segoe UI from
  `C:\Windows\Fonts`, which can't be redistributed) with Python 3 + Pillow + numpy (on the dev PC the shared venv
  `..\..\_tools\venv`): `python -I tools\splash\render_splash.py`. It also writes `splash.svg` and `splash_cs.svg`, the same design as a
  vector file for other uses (the texts stay text in Segoe UI, which can't be redistributed even as outlines). Nothing
  in `tools/` goes into a release.
- `icon/`: the app icon, the "PS" diamond (2013, Photoshop, 256×256; the PSD and the original icon are in the
  git history). `render_app_icon.py` redraws the PSD's layers (measured from their pixels) and approximates its
  Photoshop layer effects (drop shadow, outer glow, bevel, satin, text shadow), with widths and strengths fitted to
  the PSD's merged image (about 2 levels mean difference at 256 px); its docstring has the values.
  `build_icons.py` takes the 16 px image from `app_icon_16.png` (adjusted by hand in 2013) and every other size from
  the redraw (user's choice 2026-12-05). It writes `src/main/resources/img/icon.ico` (16–256 px; `launcher.rc`
  embeds it into `PS Diagram.exe`, so rebuild the exe after it changes), the Linux/macOS `icons/psdiagram-<n>.png`
  (16–512 px) and `app_icon.svg`, an SVG approximation for other uses (SVG lighting for the bevel; checked in Edge against the redraw, about 1 level mean
  difference at 256 px). Run it on Windows (Segoe UI) with Python 3 + Pillow + numpy:
  `python -I tools\icon\build_icons.py`.
  The window icon (a flowchart symbol, 2013; its original icon is in the git history) has no PSD.
  `render_window_icon.py` draws that design from values measured on its 256 px image (docstring) and writes
  `src/main/resources/img/icon_<n>.png` in 16, 20, 24, 32, 40, 48, 64, 96, 128 and 256 px, all with exact proportions
  (user's choice 2026-12-05: smooth, no pixel snapping, the 16 px included); `MainWindow.setIconImages` loads the
  same list of sizes. Run it like the other scripts: `python -I tools\icon\render_window_icon.py`. It also writes
  `window_icon.svg`, the same design as a vector file for other uses. Edit the values in the scripts, not the SVGs.
- `launcher/`: `PS Diagram.exe`, a small native Win32 C program (it replaced a C# .NET 2.0 launcher, which made users install
  .NET 3.5; that version is in the git history).
  - It finds `psdiagram.jar` in the current dir, then next to the exe. With the bundled `jre\` it runs Java **inside
    its own process**: it loads `jre\bin\client\jvm.dll` (or `server\`) and calls the jar's main class through JNI
    (`JNI_CreateJavaVM`, `sun.launcher.LauncherHelper.checkAndLoadMain`, `main` with the arguments as UTF-16), as
    java.exe does. So PS Diagram windows run under the image name `PS Diagram.exe`, and the process ends when the
    last window closes. If `jvm.dll` can't be loaded (e.g. a 64-bit `jre\`), it starts `jre\bin\javaw.exe`. Without
    `jre\` it starts `%JAVA_HOME%\bin\javaw.exe`, else (after a warning) the jar through the shell's `.jar`
    association. The arguments are also passed as `-Dpsdiagram.args` (see "Non-ANSI paths on Windows" below). Keep
    this behaviour. Exit codes: 0 started (javaw) or the app's exit code (in-process), 1 no jar,
    2 start failed, 3 Java in a non-ANSI folder, 4 the main class threw an exception.
  - `jre\bin` goes on the DLL search path (`SetDllDirectoryW`) before `jvm.dll` loads, because Windows 7/8/8.1 without
    the UCRT update have no system C runtime and Java's own copy lives there.
  - The manifest sets `activeCodePage=UTF-8` (Windows 10 1903+; older Windows ignores it without error, checked on
    8.1) and javaw's DPI settings (`true/PM`, `PerMonitorV2, PerMonitor, system`), which the in-process Java inherits.
  - Language: its messages (two tables in `launcher.c`, Czech and English, written like the bundles) follow the UI
    language: `<language>` in `%USERPROFILE%\.psdiagram\settings.xml` (a plain text search), else the Windows
    display language (`GetUserDefaultUILanguage`: Czech and Slovak → Czech, anything else → English), as
    `UiLanguage` decides it. "PS Diagram" in the messages has a non-breaking space, so Windows' auto-wrap never splits it.
  - Splash: the exe shows the jar's `SplashScreen-Image` itself through `jre\bin\splashscreen.dll`
    (`SplashInit`/`SplashSetScaleFactor`/`SplashLoadMemory`/`SplashSetFileJarName`), and picks the HiDPI variant
    for the primary monitor's scale from **inside the jar** (`img/splash@150pct.png`, `@2x`, … with the JDK's naming:
    `@<pct>pct` first, then `@<n>x` for whole scales). Without an image for the screen's own scale, it takes the
    nearest of 100–500 % in 25 % steps (`splashScales`; of two equally near, the larger). In the Czech UI it takes
    `img/splash_cs.png` and its variants instead, when the jar has them (`readSplash`). java.exe never finds those in a jar
    (JDK-8261687, JDK-8281447, still open). The images stay embedded so users can't swap them. The jar is read with
    the zip structures and `puff/` (zlib 1.3.1 `contrib/puff`, Mark Adler, zlib license, kept unchanged; CRC-checked).
  - The app starts another instance through the exe (`StartCommands.anotherInstanceThroughLauncher`) when it is next
    to the jar, and the updater restarts PS Diagram through it and lists its processes (`PS Diagram.exe`) among the
    windows that must close.
  - Unit tests of its helper functions: `test/launcher_test.c` (includes `launcher.c` with `LAUNCHER_NO_MAIN`), built
    and run by `build.ps1 -Test` into `build\test\`; it never touches `dist\`. Run it after any change under `launcher/`.
  - Keep the exe name: `JFrameSettings` file associations point at `PS Diagram.exe`.
  - `tools/launcher/build.ps1` builds it on Windows with the pinned WinLibs MinGW-w64 i686 (gcc 16.2.0, mingw-w64 14.0.0,
    msvcrt; version, URL and SHA-256 in the script header). On the dev PC, `setup.ps1` installs it to `..\tools\mingw32`,
    the script's default; elsewhere pass `-MingwBin` or set `PSD_MINGW_BIN`. The JNI headers come from the JDK 11
    (`..\tools\jdk11`; `-JdkHome` or `PSD_JDK_HOME`), whose `jar` tool also builds the test jars of `-Test` (the app's
    splash images, deflated and stored). The build is deterministic (same bytes in
    any folder, checked 2026-11-24), and `dist/PS Diagram.exe` is committed. Rebuild and commit the exe **only when its
    source changes**, so the hash stays the same and keeps its antivirus/SmartScreen reputation. `build.ps1 -Check`
    rebuilds into `build\` and fails if the result differs from `dist\`; run it after any change under `launcher/` or a
    toolchain change. There is no CI check (by the user's decision, the exe doesn't depend on GitHub).
  - The toolchain is part of the exe's identity: upgrading WinLibs changes the bytes, so do it only together with a
    launcher change, and repeat the checks below. WinLibs adds a default manifest (`default-manifest.o`) to every exe;
    `build.ps1` replaces it with an empty object (`-B build/nomanifest/`), so only `launcher.manifest` is embedded.
  - The exe is **not code-signed**, by the user's decision (no budget for paid signing; free SignPath Foundation signing
    would need an OSI license for the repo). Keep it plain to avoid false positives: no packer/UPX, keep the version
    resource and manifest.
  - **After building a new exe** (whenever `dist/PS Diagram.exe` changes), before it goes into a release:
    1. Windows test (Claude on the dev PC, or the user): put it into an unpacked release zip and check these cases: bundled JRE
       (in-process: splash at the screen's scale, window under `PS Diagram.exe`), a 64-bit `jre\` (javaw fallback),
       `JAVA_HOME` only, no JRE (warning), no jar (error, exit code 1), a file argument with spaces/diacritics, the
       Windows 8.1 VM (`psd-win81`, see `../CLAUDE.md`), and the
       non-ANSI cases (app folder, TEMP and file argument with a character outside the ANSI code page, e.g. "č" on
       code page 1252; see "Non-ANSI paths on Windows"; `tools/launcher/test/nonascii-matrix.ps1` runs one case and
       screenshots it). Also run a
       Microsoft Defender scan. Run the cases with `JAVA_TOOL_OPTIONS=-Duser.home=<a temp dir>` set (the launcher passes
       the environment on to javaw). Otherwise the app writes to the real `%USERPROFILE%\.psdiagram`: `settings.xml`
       remembers the test file as the last flowchart. Each force-killed instance also leaves a crash-recovery
       `backup_N.xml`, which the next start reopens in an extra "(zotaveno)" window (seen 2026-11-24).
    2. Upload the exe to [VirusTotal](https://www.virustotal.com/gui/home/upload) (the user agreed this is a standard
       step; uploading publishes the file, which is in this public repo anyway). Check that the SHA-256 matches the build.
    3. For every engine that flags it, check the vendor's own scanner first. For Kaspersky that's
       https://opentip.kaspersky.com/: upload the exe and wait for the dynamic analysis (~3 min). If the vendor says it's
       clean, the hit is only from that engine's VirusTotal configuration: re-run "Reanalyze" on VirusTotal after a few
       days. If the vendor's own scanner detects it, send a false-positive report through it (Kaspersky shows a "send
       for research" option with an e-mail field, which the user fills in). Once whitelisted, the hash stays clean
       across releases until the source changes.
    4. Note the result (hash, detections, reports sent) in the commit message or PR description.
  - Kaspersky's VirusTotal engine can flag the exe with the heuristic `VHO:Trojan-Downloader.Win32.Upatre.gen` (a
    tiny exe that starts another program) while Kaspersky's own OpenTIP rates it Clean; then no report is needed
    (step 3). The test and VirusTotal results of each exe are in the PR that changed it.
  - The exe imports only system DLLs (GDI32, KERNEL32, msvcrt, SHELL32, USER32).

## Non-ANSI paths on Windows (issue #4)
Every Java up to 25 (checked 2026-12-04 with Zulu 11/17 x86, 21/25 x64) uses the ANSI code page
(`sun.jnu.encoding`) for its command line, its own location and native libraries, and expands 8.3 short names
first. So a character the code page can't express (e.g. "č" in a user name on a Western European Windows) breaks
things. Junctions would work around it but were declined by the user.

On Windows 10 1903 and newer, `PS Diagram.exe` avoids all of this: it runs the bundled Java in its own process with
`activeCodePage=UTF-8`, so Java sees `file.encoding` = `sun.jnu.encoding` = UTF-8 and works from any folder (checked
2026-12-05: start from a "č" folder, JNA from a "č" TEMP, saves byte-identical to a javaw start). Every path then
counts as ANSI-safe, so the measures below don't kick in. The setting applies to that process only; javaw, cmd and
the updater keep the system code page. The measures below cover everything else: Windows 7/8/8.1 (they ignore the
setting), Java from `JAVA_HOME`, the javaw fallback, development runs and the updater.
- **Java in such a folder can't start at all** ("could not find java.dll"). The launcher shows a message in the UI language (exit
  code 3): for the bundled `jre\` it asks to move the PS Diagram folder, for Java from `JAVA_HOME` to point
  `JAVA_HOME` elsewhere or use the bundled Java.
- **Jar path**: javaw gets only the jar name, with the working directory set to the jar's folder (the launcher does
  this only when the jar path isn't ANSI-safe; `StartCommands` always, via `start /d`).
- The launcher checks the long form of the paths (`GetLongPathNameW`) and `JnaTempDir` the canonical one, because
  Java expands 8.3 short names: `C:\Users\BARAPL~1` is ASCII, but Java uses "Barča Plassová".
- **Arguments**: they are also passed as `-Dpsdiagram.args=<base64url of the UTF-8 args joined by '\n'>`
  (`LaunchArgs`, decoded in `Main`), and as `-psdir64` to the updater. The same format is in `launcher.c`, `LaunchArgs`
  and the updater's `ArgsCodec`; one shared test vector pins it in all three.
- **JNA** extracts `jnidispatch.dll` to TEMP. When TEMP isn't ANSI-safe, `JnaTempDir` sets `jna.tmpdir` to
  `%ProgramData%\PS Diagram\jna`. If JNA still fails, `NativeCall` makes the settings window disable the `.psdiagram`
  association instead of hanging the start. The updater has its own copy of `JnaTempDir` (Java 8); keep the two
  the same.
- With the Windows option "Beta: Use Unicode UTF-8 for worldwide language support" (ANSI code page 65001), every path
  counts as ANSI-safe, so none of the above kicks in. Java 11, 17 and 21 then handle "č" everywhere by themselves:
  `sun.jnu.encoding=UTF-8`, they start from such a folder, receive the arguments intact and load JNA from such a TEMP.
  Java 8 doesn't: it keeps `Cp1252`, receives the arguments garbled, and can't start from such a folder at all ("no zip
  in java.library.path"). The updater copes on Java 8 anyway: it reads `-psdir64`, and `JnaTempDir` still moves JNA,
  because `java.io.tmpdir` arrives intact. All checked 2026-12-04, with the per-exe manifest setting
  `activeCodePage=UTF-8` standing in for the system option.
- End-to-end (2026-12-04, local release rehearsal from a 1.4.5.1 dry-run build with these fixes to a 1.4.5.2 one,
  TEMP with "č"): the update works from a writable folder, through UAC from a read-only one, and with `updater.jar`
  started from a "č" folder by the app's own `cmd start /d` command (as in a real user's `~\.psdiagram`). An install
  from before these fixes can't get there: 1.4.5 hangs at startup when TEMP has such a character.
- Tests: `NonAnsiLaunchTest` (real child JVMs, Windows only, picks a character the current code page lacks),
  `LaunchArgsTest`, `StartCommandsTest`, `JnaTempDirTest`, `NativeCallTest`, `build.ps1 -Test`.

## Architecture (package `cz.miroslavbartyzal.psdiagram.app`)

- `flowchart/`: the model. A `Flowchart` is a tree of `FlowchartSegment`s holding `FlowchartElement`s, and each element wraps a
  symbol from `symbols/` (process, decision, loops, I/O, …). `layouts/` positions the symbols, and there are several
  layout styles.
- `gui/`: Swing UI. `MainWindow` is the central class. `managers/` hold edit/undo (`undoableEdits/`) and other mode logic.
  The Swing code is hand-written, with no GUI-builder files (user's decision 2026-11-30). Style: components as final
  fields initialized at declaration (locals when only the layout needs them), the window built in `buildWindow()` /
  `build*Block()` methods whose Javadoc quotes the English UI text, lambdas for listeners,
  `GroupLayout` with static imports of `DEFAULT_SIZE`/`PREFERRED_SIZE`/`RELATED`. Sample texts that size a window
  before `pack()` stay, with a comment. After a layout change, compare before/after screenshots of the window.
  `symbolFunctionForms/` are the per-symbol editors, and `documentFilters/` validate the expression syntax that users
  type.
  - Wrapping HTML labels: Swing wraps the text of an HTML `JLabel` only when it paints the label. A layout that
    needs the wrapped height gets it one pass late, and the first paint shows only the first line. This matters only
    where a label wraps at the width its container gives it and the layout uses its height; labels with fixed `<br />`
    breaks in a `pack()`ed window don't wrap. For such a label, call `symbolFunctionForms/WrappedHtml.fit` from the
    container's `setBounds`, then `invalidate()` the container for the current layout pass and
    `SwingUtilities.invokeLater(this::revalidate)` for its parents, because Swing drops a revalidate made during
    layout (see `JPanelSymbol`, `ExamplesPanel`). The Settings window has its own variant (`wrapHtmlLabels`, used
    when it fits its height). The descriptions of the code import/export windows and of the update window wrap only
    when the window is narrower than the text, and nothing fits them. Move `WrappedHtml` to `gui/` when code outside
    the symbol editors uses it.
  - Images of a window for checks: at a display scale other than 100 %, paint into an image scaled by the screen's
    scale (`Graphics2D.scale` by `getGraphicsConfiguration().getDefaultTransform().getScaleX()`). Painted at 1:1,
    HTML text laid out for the screen's scale is drawn at another one, and its runs overlap.
- Expression language: users write commands in a "PSD" pseudo-language, defined by the ANTLR4 grammars in
  `src/main/antlr4/.../parser/psd/`. Parsers are generated at build time (`antlr4-maven-plugin`). Don't commit the generated `gen/`.
  - `parser/psd` validates the expressions and translates them to JavaScript (`parser/javascript`).
  - `debug/` runs the flowchart step by step: `DebugAnimator` drives the animation, and `debug/function` evaluates the translated
    JavaScript with Rhino (`rhino-runtime`) and tracks variables and scopes.
- Code import/export: `codeImportExport/` (`Pascal`, `Java`) and `parser/` (`CodeToFlowchartConvertor`,
  `FlowchartGenerator`, `SourceCodeGenerator`). Java import uses the `parser/java` grammar. The `parser/c` grammar exists but isn't wired up
  as a feature.
- `persistence/`: XML (JAXB / EclipseLink MOXy) save/load and crash recovery.
- `network/LaunchPing` + `global/UsageStats`: the launch ping and the usage statistics (see above).
- `update/`: `Updater` fetches `/versioninfo` and downloads updates via `/download`, then hands off to the external
  `updater.jar` (Windows `cmd`). `ChangesCondenser` and friends are the JAXB model of `versioninfo.xml`, which must stay in sync
  with the web repo's copy of the same classes.
- `global/SettingsHolder`: global constants and user settings. Several instances can run, so a setting is saved on
  its own when it changes (`update()`: under `settings.lock`, re-read `settings.xml`, change that field, write it), never
  the whole stale object; the last change wins. The window state (`WINDOW_STATE`: the open diagram, `dontSaveDirectly`,
  `lastDir`, `selectedLayout`) is written at exit (`saveWindowState()`, last closed window wins), and the Settings window
  reloads the rest from the file when it opens (`reload()`). `PSDIAGRAM_SERVER`, version, build number and build profile come from
  the Maven-filtered `src/main/resources/application.properties` (`psdiagram.web.url`, `build.profile`).
- `src/main/resources/intozip/` holds files shipped next to the jar in the release zip (the example sets `examples-cs`/`examples-en`, user manual), and isn't part of the jar.

### HiDPI (Linux)
- Java's Linux (X11) backend supports only **integer** UI scales and doesn't read GNOME's Wayland scale, so on HiDPI
  screens PS Diagram would start at 1× (too small). `global/UiScale` fixes that: it reads `Xft.dpi` (`xrdb -query`),
  which GNOME/Mutter, KDE and XFCE set for X11 apps (GNOME 133 % with "Built-in Scaling for Legacy Apps" on = 192), and
  sets `sun.java2d.uiScale` = `round(dpi / 96)`.
- Precedence: `-Dsun.java2d.uiScale[.enabled]` or env `J2D_UISCALE`/`GDK_SCALE` (untouched) > the setting `uiScale`
  (`auto`/`100`/`200`, Settings window "Velikost rozhraní", shown on Linux only) > auto (Linux with `DISPLAY` only). The
  chosen scale is logged at startup (`UI scale: …`).
- `UiScale.apply()` is the **first line of `Main.main()`**: once anything touches AWT (e.g. `SettingsHolder`'s static
  block), the scale can't change. So `UiScale` must not reference `SettingsHolder`, AWT or Swing; it reads `uiScale`
  from `settings.xml` itself (StAX).
- Windows and macOS scale Java apps themselves (fractional on Windows); auto does nothing there.
- WSLg draws blank windows for Java at scale 2 (a WSLg bug; WSLg passes no scale anyway). Test on a real Linux desktop.

## UI language (Czech / English)
- `global/UiLanguage` picks the language at startup, right after `UiScale.apply()` in `Main`: `-Dpsdiagram.lang=cs|en`
  (development, tests), else the setting `language` in `settings.xml` (missing until the user picks one; read with
  StAX through `SettingsXml`, like `uiScale`), else the system language: `cs` → Czech, `sk` → Czech plus a one-time
  question (`gui/dialog/FirstStartLanguageDialog`, Slovak + English; closing it = Czech, saved), anything else →
  English. Startup logs `UI language: …`.
- Only `Locale.Category.DISPLAY` is set to the UI language. `Locale.getDefault()` and the format locale stay the
  system's (number formats, the ping's `loc`).
- The menu "Language / Jazyk" ("Jazyk / Language" in the Czech UI: the UI language's word first), a menu of its own
  next to "Settings" (always bilingual, so it is found whatever the UI language): "Čeština" / "English", the current
  language checked. A choice is saved; a different language offers a restart (`MainWindow.exit(true)`, which starts
  a new instance through `StartCommands`; Windows with the jar only, elsewhere a message says it applies at the next
  start). The dialog is in the newly chosen language (`I18n.trIn`).
- Texts: `global/I18n.tr(key, args…)` from `src/main/resources/i18n/messages.properties` (English, the base, with
  the comments) and `messages_cs.properties` (Czech), both UTF-8, no fallback to the system locale. Every text goes
  through `MessageFormat`, so a literal apostrophe is `''` everywhere and `{0}` is an argument. Keys are semantic and
  grouped by place (`flowchart.start`, `menu.language`). Write whole sentences with arguments, never text
  glued together from parts. In button and menu texts `&` marks the mnemonic (`I18n.apply(button, key)`). A missing
  key shows `⟦key⟧` and is logged. Texts not yet in the bundles are Czech literals in the code; new and changed texts
  go into the bundles, in both files. Code never decides by a displayed text: the download and update steps travel as
  `network/DownloadStatus` constants (the windows show `text()`), and state lives in flags, not in button labels.
- Translating (user's decision 2026-12-06): write the English as natural, clear English that a native speaker would
  write, not a word-for-word translation of the Czech. Keep the meaning and the information (e.g. "integer
  division"), but restructure sentences, split long ones and pick idiomatic phrasing ("with a time complexity of",
  "using the formula"). This covers the bundles, the example flowcharts, release notes and every other English text.
  Czech slips found on the way (typos, a wrong variable name, a missing detail) are fixed in the Czech text too, after
  telling the user.
- English text style (user's decisions 2026-12-06):
  - The UI calls the document a **diagram**, never a flowchart (comments and docs keep "flowchart", see
    Terminology).
  - Value types are named plainly: "a number", "a string", "a boolean", "an array", "a number or string", not
    "a numeric value" or "a string value".
  - Contractions: "can't", "couldn't", "isn't".
  - Error messages end without "!", in Czech too. The `{...!}` placeholders written into generated code keep theirs.
  - Menu items are in title case, with "…" when a dialog follows ("Save As…", "Export as PDF…").
  - The hints that start with "PS:" stay, in both languages: a postscript at the end of the message, on purpose,
    because the app is **PS** Diagram.
- Swing's own dialogs (JOptionPane buttons, JFileChooser): `gui/SwingTexts` gives every component the UI locale
  (`Locale.ROOT` for English, since the JDK's English texts are its base bundles and an `en` lookup would fall back
  to the system language first) and puts the Czech texts from `i18n/swing_cs.properties` (the JDK's own keys and
  `.textAndMnemonic` format) into `UIManager`.
- Default texts of a flowchart ("Začátek"/"Konec", "Ano"/"Ne"/"Jinak" (Start/End, Yes/No/Else)) are still saved, so
  older versions show them. On load, `persistence/DefaultTexts` (called from `MainWindow.unmarshal`, so also for undo,
  paste, recovery and the library) replaces every default (a text without `customValue` / `customDescription`) with
  the UI language's one. User-typed texts stay.
- Algorithm library: the shipped examples are in `intozip/examples-cs/` and `intozip/examples-en/` (the same
  algorithms, translated by hand, with English names and identifiers). `gui/ExamplesLoader` shows the set of the UI
  language (`examples-<code>` next to the jar) plus the user's own `examples/` folders (next to the jar,
  `~/.psdiagram`, the working folder), which show in every language. An algorithm added to one set gets its twin in
  the other. The updater replaces changed files but never deletes unknown ones, so a renamed or removed example
  stays in existing installs next to its successor. Its `ShippedExamples` deletes PS Diagram's own unchanged files
  in `examples/` (see `../ps-diagram-updater/CLAUDE.md`); extend it to these folders before renaming or removing
  a shipped example.
- The tests run in Czech: surefire sets `psdiagram.lang=cs` in the main build. The UI language is fixed for a JVM,
  so a test that must run in another language gets a surefire execution of its own: `test-en` runs
  `SaveRoundTripTest` with `psdiagram.lang=en`, so each example set is checked in its own language. Add further
  language-dependent tests to that execution.

## Terminology

Comments and docs use these terms (Czech UI/original term in brackets):
- **flowchart** (vývojový diagram). **symbol**: one object of the flowchart. Name a symbol type by its class: the
  Process, IO, Decision, Switch, For, LoopStart, LoopEnd, Comment, SubRoutine, Goto, GotoLabel, StartEnd and Ellipsis
  symbol. Each symbol class's Javadoc gives its Czech UI name.
- **element**: the `FlowchartElement` / `LayoutElement` that wraps a symbol in a segment. **segment**: a
  `FlowchartSegment`, a sequence of elements. **branch** (větev): one branch of a Decision or Switch; segment 0 is the
  else branch. **segment description** (popis segmentu): the text of a branch, e.g. "Ano"/"Ne".
- **joint** (`Joint`): a place where the user can insert a new symbol.
- **focused** (označený), never "selected" or "marked". There are two kinds: the **focused element** (the clicked
  symbol, whose edit tab is open) and the **focused joint** (where a new symbol would be inserted). Say which one.
- **connecting line (path)** (spojnice): the line between symbols. The code calls it a path (`getPathToNextSymbol`,
  `getCommentPathFromRelative`), so write "connecting line (path)" at its first mention in a comment. A comment's
  connecting line can have **bend points** (`commentBendPoint`). The GotoLabel's own line is its **hair** (`myHair`). Plain "path" means
  only the index path of an element in the segment tree (`getPathFromMainSegment`) or a file path.
- **symbol function** (funkce symbolu); its **commands** (`getCommands`) are the key/value pairs it consists of.
- **default text** / **custom text** (`customValue`, `customDescription`) of a symbol or segment description.
- **canvas** (plátno); **edit mode**, **animation mode**, **preview mode** (náhled; the code calls it `Overlook`).
- Animation: the **ball** (kulička), **step forward** / **step back**, **fast forward** (rychlý průchod; "Spustit
  rychle"), **breakpoint**. Each pass of the ball raises the **highlight level** of the symbols, connecting lines and
  segment descriptions it goes through (their colour gets stronger); a step back lowers it.
- **paired comment** (párový komentář): a Comment bound to another symbol.

UI glossary (Czech UI → English UI; the symbol names follow ISO 5807). Use these in the English bundle:

| Czech | English |
|---|---|
| Zpracování | Process |
| Vstup/Výstup | Input/Output |
| Rozhodování (vícenásobné) | Decision (Switch) |
| Mezní značka | Terminator |
| Spojka (-návěští) | Connector (label) |
| Předdefinované zpracování | Predefined process |
| Mezní značka cyklu | Loop limit |
| Výpustka | Ellipsis |
| Komentář | Comment |
| Ano / Ne / Jinak | Yes / No / Else |
| Začátek / Konec | Start / End |
| Knihovna algoritmů | Algorithm library |
| Normový layout | Standard layout |
| rychlý průchod | Fast forward |
| krok vpřed / zpět | Step forward / back |
| kulička | ball |
| Výpis proměnných | Variables |
| Bez_názvu | Untitled |
| (zotaveno) | (recovered) |
| Volby | Options |
| Velikost rozhraní | Interface size |
| (vývojový) diagram | diagram |

## Conventions

- Work on short-lived `feature/<name>` branches and open PRs into `master` (ask before pushing). Always use the `feature/`
  prefix, because branches without it are protected. Outside contributors open PRs from their forks.
- Releases: one commit sets the release version (`RELEASING new version X.Y.Z`), it gets the tag `X.Y.Z` on `master`, and the
  next commit bumps the version back to `-SNAPSHOT`. Older tags are named `vX.Y.Z` (1.4.3–1.4.5) and `version_X.Y.Z`. If an already released version needs
  a hotfix while `master` holds unreleased work, branch `release/X.Y.x` from its tag at that point, tag the fix there, and
  cherry-pick it to `master`.
- The code and comments are in English. The UI is Czech and English (see "UI language"). Write new comments in English, in a neutral voice (no "I"/"we": "replaces the variable", not "I replace the
  variable"), using the terms in "Terminology". The old TODO comments and the 2022 letter in `C.g4` stay in their
  original wording (mostly Czech). When a comment names a
  UI text, quote the English text from `messages.properties`: `"Fast forward"`. Older comments quote the Czech text
  with an English gloss: `"rychlý průchod"` (fast forward).
- Commit messages: prefer one change per commit. When it is clearer to group related changes in one commit, write one
  line per change, each starting with its own verb (the first line is the subject, then a blank line, then the rest):
  ```
  CHANGED the comments to English
  
  CHANGED the comments to one fixed terminology, listed in CLAUDE.md
  CHANGED the comments to a neutral voice
  ```
  Each line starts with one of these verbs, as the first word of a sentence (`FIXED the …`, not `FIXED: …`):
  - `ADDED`: something new (a feature, file, setting, test)
  - `CHANGED`: different behaviour, text, layout or config that is not new, a fix or an improvement; also renames and
    refactoring
  - `FIXED`: a bug
  - `ENHANCED`: an existing feature works better (faster, more capable, nicer)
  - `REMOVED`: a feature, code, files or comments deleted
  - `UPDATED`: a dependency, tool, JRE or Maven version bump
  - `RELEASING`: only `RELEASING new version X.Y.Z`

  At release time the verbs map to the release-notes categories in the `versioninfo-maven-plugin` configuration:
  `ADDED` → `features`, `ENHANCED` → `enhancements`, `CHANGED` / `REMOVED` → `changes`, `FIXED` → `fixes`, `UPDATED` →
  `others`. Don't use `extensions` for new notes. Only user-visible changes go into the release notes.
- The client talks to `http://www.psdiagram.cz` over **plain HTTP**. Its HTTP client doesn't follow http→https redirects, so the
  server keeps these endpoints on HTTP. Don't switch the URL to https without changing the server side too.
