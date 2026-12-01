Type: task
Status: ready-for-agent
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
