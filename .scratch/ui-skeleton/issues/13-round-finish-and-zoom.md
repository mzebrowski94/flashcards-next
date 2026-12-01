Type: task
Status: resolved
Session: 05d321e6-4150-401b-ad22-7af56955571a
Blocked by: 08, 11

# Round screen: "Finish" on the last Card, zoom for question and answer

## Question

The human went through Rounds by hand. Two changes to the Round screen from [Round screen for Review and Quiz](08-round-screen.md) and [Render Markdown in card answers](11-markdown-answers.md):

- **Finish**: on the last Card, once its answer is shown, the next button reads "Finish" / "Zakończ" instead of "Next card" / "Następna karta". The keys stay the same.
- **Zoom**: the text of the question and the answer (spans, list markers, code, code blocks) grows and shrinks together.
  - Two buttons in the top bar, zoom out and zoom in (Ikonli Material 2 icons, tooltips from the bundles), with the current percentage between them. They show only while the Round screen is open.
  - Keys `-` and `+` on the Round screen, typed characters like `?` (`App`'s `KEY_TYPED` filter already passes characters that have no `KeyCode` name), listed in the shortcut overlay.
  - Steps of 10 % from 70 % to 200 %, 100 % by default; a button at its limit is disabled and its key does nothing.
  - The zoom is state, like the colour mode: it is remembered in `state.properties` when it changes and restored at start (`StoredState`, `StateFile`).
  - The rest of the screen (position, breadcrumb, buttons) keeps its size.

The long question stays fixed above the scrolling answer (the human's decision; no change).

## Done when

- ViewModel tests show: "Finish" on the last Card's revealed answer and "Next card" before it; `+` and `-` changing the zoom in steps, stopping at both limits with the button disabled there; the zoom controls shown on the Round screen only; the zoom surviving a restart through the `StateStore`.
- `StateFileTest`'s round trip covers the zoom.
- `CLAUDE.md` "Done" holds.

## Answer

- **Finish**: `RoundViewModel.nextText()` reads "Finish" / "Zakończ" (`round.finish`) once the last Card's answer is shown, "Next card" before it and again after `←` from there. The keys and the press past the last answer are unchanged.
- **Zoom state**: `ShellViewModel` holds the Zoom as a percent (70-200, steps of 10, 100 by default) next to the colour mode: `zoomIn()` / `zoomOut()` stop at the limits, `zoomInDisabled()` / `zoomOutDisabled()`, `zoomText()` ("{0}%", `shell.zoomLevel`), `zoomVisible()` (true on `Screen.ROUND` only) and `zoomScale()` (1.0 at 100 %). `StoredState` gained `zoomPercent` (`withZoom`); a change is saved at once and a stored value is clamped into the range at start. `StateFile` writes it as `zoom=<percent>`; a non-number makes the file load as `StoredState.NONE`, as for the other keys.
- **Keys**: the Round declares `-` (`shell.zoomOut`, "Smaller text") and `+` (`shell.zoomIn`, "Larger text") between `←` and `Esc`, so the overlay lists them; they arrive as `KEY_TYPED` characters, also from the numpad. Not active while the end confirmation asks.
- **Top bar**: `ShellView` puts zoom out, the percentage (`.zoom-level`) and zoom in (Material 2 Outlined `ZOOM_OUT` / `ZOOM_IN`, tooltips from the bundles) before the help button, with a divider, shown only on the Round screen.
- **Scaling**: `RoundView` binds an inline `-fx-font-size: <scale>em` on the question card and on the answer (not on the "press to show the answer" hint). Labels inside follow it: `.round-question` is `1.6em` (24px at 100 %) and `.answer-marker` `1.1333em` (17px). `Text` nodes do not: a headless check showed a `Text`'s em size resolves against the scene root, not the zoomed parent, so `AnswerText(markdown, scale)` sets each span's px size itself (17px text, 15px code, times the scale) and `RoundView` rebuilds the answer when the Zoom changes. The check measured 150 % → 200 %: question 36 → 48px, spans 25.5 → 34px, code 22.5 → 30px, position 14px and hint 17px unchanged.

Next: the screen was not seen (AFK). The human should check the top-bar zoom group (spacing next to the help button, the percentage width) in both colour modes, and the Round at 200 % and 70 % with a long question and a code block. A test of the font sizes would need TestFX on `RoundView`, which the TestFX allowlist in `TestRulesTest` does not include; propose adding `RoundView` there if the human wants it kept.
