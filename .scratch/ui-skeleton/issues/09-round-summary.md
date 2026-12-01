Type: task
Status: resolved
Session: 30a62751-552d-475f-b131-652f16ce7ed6
Blocked by: 08

# Round summary screen

## Question

Build the screen a finished Round lands on.

- It shows the mode, the number of Cards gone through, the time taken (mm:ss, from an injected clock) and the Decks covered.
- Buttons with key badges:
  - `1` (also `Enter`, `R`): Review "Again" starts a new Round over the same Cards, reshuffled when shuffle is on; Quiz "New quiz" draws a new set of N Cards.
  - `2` "Change materials": Session setup with the selection kept.
  - `3` (also `Esc`) "Main menu": Home.

## Done when

- ViewModel tests show the counts and time, "Again" repeating the same Cards, "New quiz" drawing a new set, and each button's destination.
- `CLAUDE.md` "Done" holds.

## Answer

- `RoundSummaryViewModel(shell)` drives `Screen.ROUND_SUMMARY`. `RoundViewModel(shell, clock, summary)` takes an `InstantSource`, notes the instant in `start` and, on the press after the last answer, calls `summary.show(round, timeTaken, again)`. The View sees `mode()` ("Powtórka" / "Review", "Quiz"), `cards()` (the Round's Card count), `time()` (`mm:ss`; minutes go past 59, seconds are truncated) and `decks()` (each Deck covered as its breadcrumb "Category › Deck", once, in the order the Round first shows it).
- `RoundViewModel.start` now takes a `Supplier<Round>`: `SessionSetupViewModel.start` passes `Round.review(cards, shuffled, random)` or `Round.quiz(cards, count, random)` with the selected Cards, shuffle and count captured at Start. "Again" / "New quiz" (`1`, `Enter`, `R`; the label follows the mode) calls it again, so Review goes through the same Cards (reshuffled when shuffle was on) and Quiz draws a new set of N. The time restarts with each Round.
- `2` "Change materials" opens Session setup without `SessionSetupViewModel.open`, so the selection stays. `3`, `Esc` and the top-bar back button open Home.
- `ShellViewModel.open` of a screen already in the history now drops the history down to it (as opening Home already did). So "Again" from the summary does not stack screens: ending the next Round still returns to Session setup, and its back goes to Home.
- `ui.shell.RoundSummaryView`: three stat tiles (Mode, Cards, Time), a "Decks covered" panel that scrolls, and a row of key buttons with "Again" / "New quiz" as the accent one. `KeyButton` (flat button with a `KeyBadge` and a label) is shared with `RoundView`.

Next: the screen was never seen on screen (AFK). The human should finish a Round in both modes, both languages and both colour modes and check the tiles, the Decks list and the accent button. Open questions: `Enter` advances in a Round and also means "Again" on the summary, so one press too many past the last Card starts a new Round at once; should the summary ignore `Enter` for a moment, or drop it? Should the top-bar back button on the summary go to Home (as now, like `Esc`) or to Session setup? Should the Decks covered follow the tree order rather than the order the Round showed them? Ticket 10 can turn the `Supplier<Round>` that `SessionSetupViewModel` hands to `RoundViewModel.start` into the stored Session.

## Comments

- 2026-12-01, human, after finishing Rounds by hand: the summary ignores `Enter` briefly after it opens, the back button opens Session setup, and the Decks covered move up front, all in [12](12-round-summary-follow-ups.md); the Decks covered keep the order the Round showed them; arrow keys between the buttons in [14](14-arrow-keys-between-choices.md).
