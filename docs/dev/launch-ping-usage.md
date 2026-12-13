# Launch ping and usage statistics

Part of the developer docs indexed in `CLAUDE.md`. Code: `network/LaunchPing`, `global/UsageStats`.

- The request is a GET with `Accept: Date` and the User-Agent `psdiagram-<ver>(<build>)`, which the server's
  `PSDWicketFilter` and the monthly report recognise as a launch. It carries one more header, `psdiagram-info`:
  URL-encoded `k=v&...`, schema `v=1`. The keys are listed in `LaunchPing`/`UsageStats`, the web's `logger/PsdInfo` whitelists (launch and usage) and the report;
  keep the three in sync.
- Content: a random install ID (`installId` in `settings.xml`), the computer-name hash (first 10 hex chars of
  SHA-1 of the lower-case name, the same as the server and the report), OS/Java/locale/screen (`arch`/`jvm` are the
  JVM's; `osarch` is Windows' own architecture, `amd64`/`x86`/`arm64`, for deciding on a 64-bit JRE), `first=1` (no
  `settings.xml` yet), `upd=<previous version>` (`lastRunVersion`; `old` = previous version unknown), `file=1` (started with a
  diagram), `exe` (Windows only, when `PS Diagram.exe` doesn't work, see below), `usage=off` (the user turned the usage statistics off), `lang` (the UI language, `cs`/`en`; `loc` stays
  the system locale) and `langset=1` (the user chose the language in the app). The launch ping always carries these
  fields.
- `exe` (`global/LauncherStatus`): `blocked` = Windows refused to start the launcher, `kept` = the update couldn't
  replace it and the previous version's one runs, `missing` = the file isn't there, `unused` = it is there but PS
  Diagram was started without it (`PS Diagram.cmd`, the javaw file association). The updater and
  `MainWindow.runAnotherInstance` pass `blocked`/`kept` in the environment variable `PSDIAGRAM_EXE`, only to the
  instance they start; a later start of a blocked launcher's PS Diagram reports `unused`. A computer where PS Diagram
  doesn't start at all sends nothing.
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
