# Non-ANSI paths on Windows (issue #4)

Part of the developer docs indexed in `CLAUDE.md`.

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
