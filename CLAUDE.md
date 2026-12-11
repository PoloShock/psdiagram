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
- `NoClassDefFoundError` for classes that exist: the IDE rebuilt `target/` during the run. Rerun.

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

## Topic docs (`docs/dev/`)
Read the doc before working on its topic:
- `launch-ping-usage.md`: the launch ping (`psdiagram-info` header) and the usage counters (`POST /usage`, opt-out).
  Read before changing `network/LaunchPing`, `global/UsageStats` or their keys (kept in sync with the web).
- `release-profile.md`: what `-P release` builds and packages (JRE, Linux/macOS launchers, update zip), and how the
  Czech and English release notes are written. Read before a release or a change to the release profile.
- `build-tools.md`: the Maven plugins, the splash and icon scripts in `tools/`, resource filtering. Read before
  changing them, the splash/icon images or the pom's resources.
- `launcher.md`: `PS Diagram.exe` (in-process Java, splash, languages, deterministic build, the checks after
  building a new exe). Read before any change under `tools/launcher/`.
- `non-ansi-paths.md`: how the launcher, `LaunchArgs`, `JnaTempDir` and the updater handle paths the ANSI code page
  can't express. Read before changing start-up, arguments, JNA or paths on Windows.
- `swing-gui.md`: the Swing code style, wrapping HTML labels, window images for checks. Read before changing `gui/`.
- `hidpi-linux.md`: `global/UiScale`. Read before changing UI scaling or the start of `Main.main()`.
- `ui-language.md`: Czech/English UI, the bundles, translation rules, English text style, the UI glossary, example
  sets, language-dependent tests. Read before adding or changing any UI text.
- `app-behaviour.md`: the terminology, and how the app behaves for the user and why. Read before writing comments
  or changing anything the user guide on the web shows; such a change updates the guide too.

New topic detail goes into a doc here, with an index line; this file keeps only what every task needs.

## Architecture (package `cz.miroslavbartyzal.psdiagram.app`)

- `flowchart/`: the model. A `Flowchart` is a tree of `FlowchartSegment`s holding `FlowchartElement`s, and each element wraps a
  symbol from `symbols/` (process, decision, loops, I/O, …). `layouts/` positions the symbols
  (`TBLRLayout`, see `docs/dev/app-behaviour.md`).
- `gui/`: Swing UI. `MainWindow` is the central class. `managers/` hold edit/undo (`undoableEdits/`) and other mode logic.
  The Swing code is hand-written, with no GUI-builder files; its style rules are in `docs/dev/swing-gui.md`.
  `symbolFunctionForms/` are the per-symbol editors, and `documentFilters/` validate the expression syntax that users
  type.
- Expression language: users write commands in a "PSD" pseudo-language, defined by the ANTLR4 grammars in
  `src/main/antlr4/.../parser/psd/`. Parsers are generated at build time (`antlr4-maven-plugin`). Don't commit the generated `gen/`.
  - `parser/psd` validates the expressions and translates them to JavaScript (`parser/javascript`).
  - `debug/` runs the flowchart step by step: `DebugAnimator` drives the animation, and `debug/function` evaluates the translated
    JavaScript with Rhino (`rhino-runtime`) and tracks variables and scopes.
- Code import/export: `codeImportExport/` (`Pascal`, `Java`) and `parser/` (`CodeToFlowchartConvertor`,
  `FlowchartGenerator`, `SourceCodeGenerator`). Java import uses the `parser/java` grammar. The `parser/c` grammar exists but isn't wired up
  as a feature.
- `persistence/`: XML (JAXB / EclipseLink MOXy) save/load and crash recovery.
- `network/LaunchPing` + `global/UsageStats`: the launch ping and the usage statistics (`docs/dev/launch-ping-usage.md`).
- `update/`: `Updater` fetches `/versioninfo` and downloads updates via `/download`, then hands off to the external
  `updater.jar` (Windows `cmd`). `ChangesCondenser` and friends are the JAXB model of `versioninfo.xml`, which must stay in sync
  with the web repo's copy of the same classes.
- `global/SettingsHolder`: global constants and user settings. Several instances can run, so a setting is saved on
  its own when it changes (`update()`: under `settings.lock`, re-read `settings.xml`, change that field, write it), never
  the whole stale object; the last change wins. The window state (`WINDOW_STATE`: the open diagram, `dontSaveDirectly`,
  `lastDir`, `selectedLayout`) is written at exit (`saveWindowState()`, last closed window wins), and the Settings window
  reloads the rest from the file when it opens (`reload()`). `PSDIAGRAM_SERVER`, version, build number and build profile come from
  the Maven-filtered `src/main/resources/application.properties` (`psdiagram.web.url`, `build.profile`).
- `src/main/resources/intozip/` holds files shipped next to the jar in the release zip (the example sets `examples-cs`/`examples-en`), and isn't part of the jar.
- `global/UiScale` (Linux HiDPI, `docs/dev/hidpi-linux.md`) and `global/UiLanguage` (`docs/dev/ui-language.md`) run first in `Main.main()`.

## Conventions

- Work on short-lived `feature/<name>` branches and open PRs into `master` (ask before pushing). Always use the `feature/`
  prefix, because branches without it are protected. Outside contributors open PRs from their forks.
- Releases: one commit sets the release version (`RELEASING new version X.Y.Z`), it gets the tag `X.Y.Z` on `master`, and the
  next commit bumps the version back to `-SNAPSHOT`. Older tags are named `vX.Y.Z` (1.4.3–1.4.5) and `version_X.Y.Z`. If an already released version needs
  a hotfix while `master` holds unreleased work, branch `release/X.Y.x` from its tag at that point, tag the fix there, and
  cherry-pick it to `master`.
- The code and comments are in English. The UI is Czech and English (see `docs/dev/ui-language.md`). Write new comments in English, in a neutral voice (no "I"/"we": "replaces the variable", not "I replace the
  variable"), using the terms in `docs/dev/app-behaviour.md`. The old TODO comments and the 2022 letter in `C.g4` stay in their
  original wording (mostly Czech). When a comment names a
  UI text, quote the English text from `messages.properties`: `"Fast forward"`. Older comments quote the Czech text
  with an English gloss: `"rychlý průchod"` (fast forward).
- Commit messages: prefer one change per commit. When it is clearer to group related changes in one commit, write one
  line per change, each starting with its own verb (the first line is the subject, then a blank line, then the rest):
  ```
  CHANGED the comments to English
  
  CHANGED the comments to one fixed terminology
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
