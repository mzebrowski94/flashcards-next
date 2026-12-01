Type: task
Status: resolved
Blocked by: 03

# Keyboard shortcuts: per-screen bindings, key badges and help overlay

## Question

Make every action reachable from the keyboard and show how.

- Each screen's ViewModel declares its shortcuts: key combination, an i18n label, the action. The shell installs the current screen's shortcuts and the global ones (map Notes, "Keyboard") and removes them when the screen changes.
- A button with a shortcut shows a small key badge (sizes from the tokens).
- `F1` or `?` opens an overlay listing the global shortcuts and the current screen's, in the current language; `Esc`, `F1`, `?` or a click outside closes it. The top bar's `?` button opens it too.
- Plain keys (digits, `Space`, letters) do not fire while a text field has focus.
- `Ctrl+Q` quits from any screen.

## Done when

- ViewModel tests show the overlay's list changing with the screen and the language.
- A test shows a plain-key shortcut ignored while a text field has focus.
- `CLAUDE.md` "Done" holds.

## Answer

- `viewmodel` `dev.projectf.viewmodel.shell`: `Shortcut(List<String> keys, String labelKey, Runnable action)` and `ShortcutHint(List<String> keys, String label)`. `ShellViewModel` now takes a third constructor argument, the quit action (`App` passes `Platform::exit`). It owns the global Shortcuts (`F1`/`?` overlay, `Ctrl+L`, `Ctrl+D`, `Ctrl+Q`); a screen adds its own with `declareShortcuts(Screen, List<Shortcut>)`, and only the current screen's are active. `press(String keys, boolean typingInTextField)` runs the matching Shortcut and returns whether it handled the key.
- Key strings: `Ctrl+`, `Shift+`, `Alt+` (in that order) before the JavaFX `KeyCode.getName()` (`1`, `Space`, `Esc`, `Enter`, `Right`, `F5`, `A`), or a typed character that has no `KeyCode` name (`?`). The same string is the badge and overlay text.
- Plain keys (no `Ctrl` or `Alt`, and a single character or `Space`) do nothing while a `TextInputControl` has focus.
- While the overlay is open, `Esc`, `F1` and `?` close it, the global Shortcuts still fire (switching the language updates the open overlay), and every other key is swallowed. A click outside the panel or the top bar's `?` button (`openOverlay`/`closeOverlay`) also drive it.
- `App` replaced the `Ctrl+L`/`Ctrl+D` accelerators with two scene event filters: `KEY_PRESSED` builds the key string from code and modifiers, `KEY_TYPED` passes characters without a `KeyCode` name, and a handled key is consumed.
- `ui` `dev.projectf.ui.shell.KeyBadge` is the key badge (style class `key-badge` in `app.css`, sizes from the tokens); the top bar's `?` button carries an `F1` badge. The overlay is a `StackPane` layer over the shell, id `#shortcut-overlay`.

Facts later tickets depend on:

- A screen's ViewModel exposes its `List<Shortcut>` and `App` passes it to `shell.declareShortcuts(screen, ...)`; label keys live in the shared `messages_*.properties`. For `Esc` = back, use `shell::back`.
- A button with a Shortcut shows `new KeyBadge(key)` with the same key string the Shortcut declares.

Next: the `?` path goes through `KEY_TYPED` and is covered only by ViewModel tests; the human should press `?` (Shift+/) once on a real keyboard. Key names in badges (`Space`, `Esc`, `Enter`) are not translated; whether Polish should read `Spacja` is a product question. The top-bar `?` button's `F1` badge is not in the prototype; drop it if it looks crowded.
