# App behaviour and terminology

How the app behaves from the user's side, and why, so that intended behaviour isn't "fixed" by mistake. The user
guide on the web (`psdiagram.cz/pruvodce`, `psdiagram.com/guide`; `../ps-diagram-web`, `GuidePage.html` and
`GuidePage_en.html`) describes the same behaviour for users; this doc adds the classes and the intent.

**A change that the user can see updates the guide** in both languages, and its pictures and films when they show the
changed part (recipe: `../ps-diagram-web/docs/dev/guide-pictures.md`). Before each release, the guide is checked
against the commits since the last release (`RELEASING.md` in the workspace, step "Guide check").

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

The UI glossary (Czech UI → English UI) for the English bundle is in `ui-language.md`.

## Editing
- **Paired focus.** The focused element and the focused joint go together: focusing a symbol also focuses the joint
  after it (`AbstractLayout.setFocusedElement` → `findMeJoint`), and after an insertion the joint after the new symbol
  is focused. So the user fills in a symbol's function and adds the next symbol without clicking the canvas; the
  guide's first diagram relies on it.
- **Where a comment goes.** A new Comment pairs with the focused element, or with the focused joint when the user
  clicked a joint (`FlowchartEditManager`). The dashed frame around the focused element or joint shows the target.
- **Symbols carry their branches.** Cut, copy, delete and drag take a Decision, Switch or loop with all of its
  segments (`FlowchartEditManager.removeFocusedElement` and the edit actions).
- **Comment bend points.** Pointing at a comment's connecting line highlights it; dragging it adds a bend point;
  "Delete Symbol" on a bend point removes it (`FlowchartCommentSymbolManager`).
- **A comment follows the size of its symbol** (`Comment.followSymbolSize`, called by `TBLRLayout`). Its coordinates
  lead from the center of the symbol, so when the size changes, the comment and its bend points keep their distance from
  the symbol's edge (or their proportional place along it). The original size brings back the original position. A
  loaded comment stays where it was saved.
- **Symbols without a function**: Comment, SubRoutine (Predefined process) and Ellipsis have text only; the Function
  tab shows `mainWindow.function.none` (`MainWindow.buildFunctionTab`) and the animation passes them without effect.

## Layout
- The layout in use, `TBLRLayout` ("Normový", standard; the only entry of `EnumLayout`, whose `LRTBLayout` entry is commented out), follows ČSN ISO 5807
  as closely as possible: the flowchart grows down and to the right, the preferred direction of the standard, and a
  loop body is indented one level to the right, so nested loops stay readable.
- **Shrinking** (`layout.sizeTrimming`, off by default) packs the symbols tighter; it is meant for printing and
  exporting. **Expand the Switch symbol** gives each Switch branch its own line at the end.
- **Line breaks in long default texts** (`layout.wrapDefaultTexts`, on by default): see "Generated texts".
- The three options ("Layout Settings") are saved in `settings.xml` when they change, not in the diagram. A running
  window keeps its own state when another instance changes them.
- Connecting lines after a Goto (break, continue, goto) are drawn grey and dashed (`AbstractLayout`, `gotoStroke`):
  the flow never goes that way, because the connector jumps elsewhere.

## Animation
- **Colours of a run** (`DebugAnimator`): grey = not passed, blue = passed once, then each pass shifts the hue through
  `pathColors` (25 levels + 1 for "not passed"); from the 25th pass on the colour stays (almost white).
- **Intermediate results**: the text above a passed symbol is its function with the values of its last pass
  (`FunctionResult.progressDesc`, set in `ElementFunctionBed`, drawn by `DebugAnimator`), e.g. `9 > 100` above
  `max > 100`, or `a ← 7` for an input.
- **Frames**: a blue dashed frame marks the symbol that runs next, a red dashed frame a breakpoint
  (`DebugAnimator`, `BREAKPOINT_COLOR`). Breakpoints are toggled by a double-click or the context menu
  (`FlowchartDebugManager.toggleBreakpoint`) and cleared when the user leaves animation mode
  (`FunctionManager.exitAnimMode`).
- **Step back** keeps up to 1000 steps, variable values included (`FunctionManager`, `STACKLIMIT`).
- **Input** (`InputValue`, the input dialog): the user can type text without quotes. A number (optional `+`/`-`,
  digits, optional `.` and digits; no leading zero, no exponent), `true`, `false`, `null`, an array of constants
  (may be empty or nested; grammar rule `solo_ConstantArray`) and a text in quotes have the same meaning as in an
  expression. Anything else is a string exactly as typed, with its quotes and backslashes: `say "hi"`, `C:\temp`,
  `007`, `[yes, no]`. A decimal comma is not a number on purpose: `3,5` is a string. The text above the symbol shows
  the stored value (`+5` → `a ← 5`).
- **"Stop" in the input and output dialogs** pauses the run before the symbol, which stays the next one to run; an
  input stores nothing (`FunctionResult.notExecuted`, `FunctionManager.next`). The button is shown only during Play and
  Fast forward, because a single step has no run to stop. Esc and closing the dialog always mean the same as "Stop",
  also during a single step.
- **A symbol function that can't be evaluated** (a variable without a value, an item of a missing array row, an unknown
  function) pauses the run in the same way, before the symbol, after a message in the UI language
  (`ElementFunctionBed.getErrorMessage`). Rhino's own text goes only to the log.

## Export to source code
- **Variables in Java** (`codeImportExport/Java`) follow the setting "Variable scope". With "Global scope", all of them
  are listed at the top of `main` with a placeholder for the type, and a for loop uses the listed variable
  (`for (i = 1; …)`). With "Block scope", a variable is declared where it first gets a value, so a for loop declares its
  own (`for (int i = 1; …)`), unless the variable exists in a block around it. The Pascal export lists the variables at
  the top in both cases.
- **A Java for-each loop always declares a variable** (`for (var x : arr)`). A variable used only in its for-each loops
  is therefore not listed at the top. When the variable is already declared, the loop gets a helper and passes the
  item on: `for (var item : arr) { x = item; …`. The helper is named `item`, or `item2`, `item3`… when the flowchart
  uses the name.

## Generated texts
- A symbol's default text is made from its function: `←` for an assignment (`For`, `ElementFunctionBed`), and the
  forms show `!=` as `≠` and `!` as `¬` (`AbstractSymbolFunctionForm.convertToPSDDisplayCommands`). The Goto shows
  BR (break) or CT (continue), or the label name.
- **A long default text gets line breaks** (`symbols/DefaultTextWrapper`), because a symbol keeps its ratio and one long
  line makes it big in both directions. Reading well comes first: each place (before `||`, after `←`, between words...)
  has a penalty, and so does the size above `COMFORTABLE_SIZE`; the lowest sum wins. So a text stays on one line while
  its symbol is only a little bigger. A message (only one quoted text) splits sooner than a formula. A break that
  leaves a short piece up to its bracket or the end of the text (`-50)`, `+1`) costs more. Plain words outside quotes
  (a text that isn't a command) and a list without spaces in quotes (`"2,4,6,8"`) can break too. The penalties were
  tuned on the shipped examples: check all of them after a change.
- The line breaks are a part of the default text the user sees (`getDefaultValue`, also on the "Symbol text" tab), so
  a user who starts editing it keeps them. Custom texts and comments never get automatic line breaks.
- **Files hold the default text on one line** (`AbstractSymbol.getValueAndSize`), because the line breaks depend on the
  font and the setting; `afterUnmarshal` adds them again. Undo, copy and drag go through the same XML. The crash
  recovery saves from its own thread every second, so getting or saving a text mustn't change the symbol.
- Users can replace the text (custom text, "Default text" unticked); the run always follows the function.
- **A custom text that differs from the default one only by whitespace follows the function**
  (`symbols/CustomTextFollower`, called from `AbstractSymbol.setDefaultValue` and, for a branch text,
  `FlowchartSegment.setDefaultDescripton`): the user's line breaks and spaces stay, and a break next to the edit stays
  with its operator. While the function is incomplete, the text stays as it is and waits. Any other custom text stays.
  "Default text" stays unticked during the edit even when the user's line breaks meet the automatic ones.
