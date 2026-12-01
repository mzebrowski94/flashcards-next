Type: task
Status: ready-for-agent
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
