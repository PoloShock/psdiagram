# Launcher `PS Diagram.exe` (`tools/launcher/`)

Part of the developer docs indexed in `CLAUDE.md`.

- `launcher/`: `PS Diagram.exe`, a small native Win32 C program (it replaced a C# .NET 2.0 launcher, which made users install
  .NET 3.5; that version is in the git history).
  - It finds `psdiagram.jar` in the current dir, then next to the exe. With the bundled `jre\` it runs Java **inside
    its own process**: it loads `jre\bin\client\jvm.dll` (or `server\`) and calls the jar's main class through JNI
    (`JNI_CreateJavaVM`, `sun.launcher.LauncherHelper.checkAndLoadMain`, `main` with the arguments as UTF-16), as
    java.exe does. So PS Diagram windows run under the image name `PS Diagram.exe`, and the process ends when the
    last window closes. If `jvm.dll` can't be loaded (e.g. a 64-bit `jre\`), it starts `jre\bin\javaw.exe`. Without
    `jre\` it starts `%JAVA_HOME%\bin\javaw.exe`, else (after a warning) the jar through the shell's `.jar`
    association. The arguments are also passed as `-Dpsdiagram.args` (see `non-ansi-paths.md`). Keep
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
  - The app starts another instance through the exe (`StartCommands.launcherProcess`) when it is next
    to the jar, and the updater restarts PS Diagram through it. Both start it as a direct child process, so a block by
    Windows or an antivirus comes back as an error, and they start the jar with javaw instead. The updater also
    continues when the exe can't be unpacked or copied. It lists the exe's processes
    (`PS Diagram.exe`) among the windows that must close.
  - Unit tests of its helper functions: `test/launcher_test.c` (includes `launcher.c` with `LAUNCHER_NO_MAIN`), built
    and run by `build.ps1 -Test` into `build\test\`; it never touches `dist\`. Run it after any change under `launcher/`.
  - Keep the exe name: the `.psdiagram` file association points at `PS Diagram.exe`. `FileAssociation` picks the
    command: the app checks the association at every start and registers the program that runs it, so an app started
    with javaw (the exe is blocked) registers `javaw -jar psdiagram.jar`, and the next start through the exe registers
    the exe again. A double-click through javaw passes the file name in the ANSI code page (`non-ansi-paths.md`).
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
       Windows 8.1 VM (`psd-win81`, see the workspace `../../../CLAUDE.md`), and the
       non-ANSI cases (app folder, TEMP and file argument with a character outside the ANSI code page, e.g. "č" on
       code page 1252; see `non-ansi-paths.md`; `tools/launcher/test/nonascii-matrix.ps1` runs one case and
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
