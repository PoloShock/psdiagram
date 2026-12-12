# UI language (Czech / English)

Part of the developer docs indexed in `CLAUDE.md`. Code: `global/UiLanguage`, `global/I18n`.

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
  in `examples/` (see `../../../ps-diagram-updater/CLAUDE.md`); extend it to these folders before renaming or removing
  a shipped example.
- Links to the web: the Czech UI opens psdiagram.cz, the English one psdiagram.com (pom property
  `psdiagram.web.url.en`; development builds open `http://localhost/en`). Links the user opens in a
  browser (the "About" window, the update window on Linux and macOS) take the address from `SettingsHolder.webUrl()` and their text from `webName()`;
  requests to the server (ping, updates) use `PSDIAGRAM_SERVER`. The changelog link of the update window comes from
  the release notes (`changelogurl` in `pom.xml`, one for each language).
- The tests run in Czech: surefire sets `psdiagram.lang=cs` in the main build. The UI language is fixed for a JVM,
  so a test that must run in another language gets a surefire execution of its own: `test-en` runs
  `SaveRoundTripTest` with `psdiagram.lang=en`, so each example set is checked in its own language. Add further
  language-dependent tests to that execution.

## UI glossary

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
