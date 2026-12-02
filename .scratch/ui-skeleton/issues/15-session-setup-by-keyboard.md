Type: task
Status: resolved
Session: 3f892bce-095f-4772-a693-023746f306cf
Blocked by: 07, 14

# Session setup by keyboard: Space in the tree, arrows between panels

## Question

The human tried Session setup by keyboard. The arrows move through the tree, but there is no way to check a row: `Space` should toggle it (`SessionSetupView` installs an `onKeyPressed` handler for it, which evidently does not run or does not reach the row; find out why) and `Enter` starts the Session, as now. The human also wants to reach the mode panel without the mouse:

- In the tree, `Right` moves to the mode panel and `Left` in the mode panel moves back to the tree, to the row it left. Categories stay expanded; collapsing by keyboard goes away (the disclosure arrow still works with the mouse).
- In the mode panel, `Up` / `Down` move between Review, the Shuffle switch, Quiz, the Quiz count field and Start. `Space` chooses the mode under the highlight, or flips the Shuffle switch; on the Quiz count field the digits type as now. `Enter` starts the Session from anywhere, as now; `1` and `2` still choose the mode.
- Show where the user is the way [Arrow keys between menu choices](14-arrow-keys-between-choices.md) shows its highlight; reuse its implementation where it fits.
- The human asked to be sparing with on-screen hints: no new hint rows. The shortcut overlay lists `Space`, the arrows and the panel switch for this screen.

## Done when

- ViewModel tests show the mode-panel highlight moving and `Space` choosing a mode and flipping Shuffle.
- A headless TestFX test shows `Space` checking the focused tree row, and `Right` / `Left` moving between the tree and the mode panel; this is where the View wiring is the risk.
- The `Space` failure has a row in `docs/workflow.md` when its cause differed from what it looked like.
- `CLAUDE.md` "Done" holds.

## Answer

- **Why `Space` did nothing**: `TreeViewBehavior` (JavaFX 27) maps plain `Space` to `toggleFocusOwnerSelection()`. Its input-map handler runs before the View's `setOnKeyPressed` handler on the same node, so it first deselected the selected row and the View then found `getSelectedItem() == null`. `SessionSetupView` now handles `Space` in an `addEventFilter(KeyEvent.KEY_PRESSED, …)` on the tree, toggles `getFocusModel().getFocusedItem()` and consumes the key. Row in `docs/workflow.md`.
- **`Shortcut` gained an `active` condition** (`BooleanSupplier`, the fourth record component; the old constructors default it to always). `ShellViewModel.press` does not take an inactive Shortcut's keys, so they reach the focused control. That is how `Up`/`Down` keep moving through the tree.
- **`SessionSetupViewModel`**: `modePanel()` (a `BooleanProperty`) says whether the keys go to the mode panel. A `Highlight` runs over Review, Shuffle, Quiz, the Quiz count field and Start; Start is skipped while it cannot start, and the highlight does not wrap. `reviewHighlighted()`, `shuffleHighlighted()`, `quizHighlighted()`, `quizCountHighlighted()`, `startHighlighted()` are true only while `modePanel` holds. New Shortcuts, listed in the overlay at the end:
  - `Up`/`Down` "Move in the tree or the mode panel" (`setup.move`), taken only in the mode panel.
  - `Space` "Check the row, choose the mode or flip Shuffle" (`setup.choose`), taken only in the mode panel. It runs the highlighted choice, so on Start it starts and on the Quiz count field it does nothing.
  - `Right`/`Left` "Switch between the tree and the mode panel" (`setup.panel`), always taken, so the tree no longer expands or collapses by keyboard.
  - `open`/`resume` put the keys back in the tree and the highlight back on Review. `Enter`, `1` and `2` are unchanged.
- **View**: `ui.shell` `PanelFocus.follow(screen, modePanel, onQuizCount, tree, modes, quizCount)` moves the keyboard focus to the tree, to the mode panel (`#mode-panel`, the `VBox` itself) or, when the highlight is on it, to the Quiz count field, so digits type there as before. It also sets `modePanel` when a click or `Tab` puts the focus in the tree or the mode panel. It waits for the tree to be visible, because the tree is hidden for a moment as the screen opens (`empty()` holds until the scan sets `loading`) and `requestFocus` ignores a hidden node (row in `docs/workflow.md`). The tree keeps its focused row, so `Left` returns to the row it left. `HighlightOutline` draws the ring on both mode headers, the Shuffle row, the Quiz count field and Start; `app.css` adds `.shuffle-row:highlighted` and `.text-field:highlighted`.
- **Tests**: `SessionSetupViewModelTest` covers the highlight moving and stopping, Start being skipped, `Space` choosing a mode, flipping Shuffle and starting, and the tree keeping `Up`/`Down`/`Space`. `AppTest` (headless TestFX) covers clicking a row, `Up`, then `Space` checking and unchecking the focused row, and `Right`/`Left` moving the focus between the tree and the mode panel and back to the same row. The TestFX allowlist in `TestRulesTest` has only `AppTest`, so these two tests live there. Its `@Start` now writes a stored Session, which Home's `2` resumes.

Next: the screen was not seen (AFK). The human should check the following in light and dark mode:
- The rings on the mode headers, the Shuffle row and the Quiz count field.
- That the mode panel, focused as a whole, shows no focus ring of its own.

`Left`/`Right` inside the Quiz count field now switch panels instead of moving the caret; in a field of a few digits this seemed acceptable. Should the TestFX allowlist get a separate Session setup test class instead of growing `AppTest`? That is the human's call in `TestRulesTest`.
