Type: task
Status: ready-for-agent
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
