# Swing GUI code (`gui/`)

Part of the developer docs indexed in `CLAUDE.md`.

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
