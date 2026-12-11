# Build tools (`tools/`)

Part of the developer docs indexed in `CLAUDE.md`. The launcher exe has its own doc: `launcher.md`.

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

## Resource filtering
`application.properties` is the only Maven-filtered resource (version, build number, profile, server URL for
`SettingsHolder`). The plain resource copy must keep excluding it, or the unfiltered copy overwrites the filtered one
(it did with `maven-resources-plugin` 3.4.0, which is now pinned). `ApplicationPropertiesTest` guards this.
