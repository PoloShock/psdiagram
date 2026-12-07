# HiDPI (Linux)

Part of the developer docs indexed in `CLAUDE.md`. Code: `global/UiScale`.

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
