# Release profile (`-P release`): Windows only

Part of the developer docs indexed in `CLAUDE.md`.

It builds the shaded `-with_dependencies` jar with Main-Class and Build-Number (`buildnumber-maven-plugin` increments
`buildNumber.properties`). Using `versioninfo-maven-plugin` (the author's own plugin), it merges the release notes from the pom
into `$PSD_DATA_DIR/versioninfo.xml` (Czech, execution `release-notes-cs`) and `$PSD_DATA_DIR/versioninfo_en.xml` (English,
execution `release-notes-en`; the plugin starts the file when it doesn't exist yet). Antrun then packages
`target/PSD_DATA/` from these parts:
- `PS_Diagram_<ver>.zip`, which bundles the JRE given by `-Dpsd.jre.dir=<unpacked JRE>` (the build fails without it),
  plus the launcher `tools/launcher/dist/PS Diagram.exe`. The bundled JRE is a 32-bit Java 11 (so it also runs on 32-bit
  Windows); since Temurin has no 32-bit Windows builds after 11.0.29, it is Azul Zulu (pinned on the dev PC, see
  the workspace `../../../CLAUDE.md`)
- `PS Diagram (Java).cmd` (source `src/main/resources/intozip/`): starts the app with `jre\bin\javaw.exe`, for users whose
  Windows or antivirus blocks the unsigned `PS Diagram.exe`. The updater's "PS Diagram.exe is blocked" message and the
  web's download page name this file, so keep its name. ASCII, CRLF (`.gitattributes`)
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
- `PSD-update_<ver>.zip`, which contains `psdiagram.updater` from the local Maven repo (built from `../../../ps-diagram-updater`, which must be `mvn install`ed with the same version)

The user guide is a web page (`psdiagram.cz/pruvodce`, `psdiagram.com/guide`; Help menu, F1), not part of the release.

Before a release build, `mvn -B -f tools install` the plugins (see `build-tools.md`) and `mvn install` the updater. The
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
see the workspace `../../../RELEASING.md`.
