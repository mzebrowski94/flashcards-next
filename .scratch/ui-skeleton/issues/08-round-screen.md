Type: task
Status: resolved
Session: 15de38d8-61ab-41db-a002-58a61cbc5865
Blocked by: 07

# Round screen for Review and Quiz

## Question

Build the screen where the user goes through a Round's Cards.

- **Top area**: the position "Karta 12 z 48" / "Card 12 of 48", the current Card's breadcrumb "Category › Deck" as a pill at the right, and a thin progress bar below.
- **Card** (prototype layout "B Wide cards"): the question on its own card; the answer on a second card below it with an accent edge, which before the reveal holds a `Space` hint. `Space`, `Enter` or `→` reveals the answer, the question staying visible; with the answer shown, the same keys go to the next Card. `←` goes to the previous Card, shown with its answer revealed; on the first Card it does nothing. Mouse buttons "Show answer" / "Next" and "Previous" do the same. No flip animation. A hint row at the bottom shows the keys with badges.
- The answer is plain wrapped text for now (Markdown in ticket 11); long content scrolls.
- `Esc` or the back button asks for confirmation (`Enter` ends the Round, `Esc` cancels); ending returns to Session setup with the selection kept.
- Past the last Card's answer, the next press shows the Round summary (a placeholder until ticket 09).
- Both modes use this screen; only the title differs (Review / Quiz).

## Done when

- ViewModel tests show: the reveal-then-next sequence, going back showing the answer, nothing happening on `←` at the first Card, position and breadcrumb following the Card, the confirmation, and the summary after the last Card.
- `CLAUDE.md` "Done" holds.

## Answer

- `RoundViewModel(shell)` replaces the placeholder. `start(Round)` resets to the first Card with the answer hidden, sets the screen title from `Round.mode()` ("Powtórka" / "Review", "Quiz") and opens `Screen.ROUND`. `next()` (`Space`, `Enter`, `Right`) reveals the answer, then goes to the next Card; after the last answer it opens `Screen.ROUND_SUMMARY`. `previous()` (`Left`) shows the previous Card with its answer revealed and does nothing on the first Card. The View sees `position()` ("Karta 12 z 48"), `breadcrumb()` (Category path and Deck joined by ` › `; just the Deck for a Deck at the Library root), `progress()` (position / size), `question()`, `answer()`, `revealed()`, `nextText()` ("Show answer" / "Next card"), `previousDisabled()` and `confirming()`.
- Ending: `Esc`, the back button and the "End round" button call `askToEnd()`. While it asks, the Round screen's shortcuts are only `Enter` (`end()`, back to the previous screen, Session setup, with the selection kept) and `Esc` (`cancelEnd()`), and the shortcut overlay lists those two.
- `ShellViewModel`: the screen shortcuts are an observable map, so the overlay follows a screen that declares new ones while it is open. `declareTitle(screen, key)` lets a screen change its title, and `declareBack(screen, action)` replaces what the back button does there (default: the previous screen, now `previous()`). Both are package-private. `RoundViewModel` declares its own shortcuts, title and back action, so `App` does not declare them for `ROUND`.
- `Screen.ROUND_SUMMARY` ("Podsumowanie rundy" / "Round summary") has no View yet, so `ShellView` shows its empty placeholder. `GLOSSARY.md` has Round summary.
- `ui.shell.RoundView` follows "B Wide cards": the meta row (position, breadcrumb pill), a thin progress bar, the question card, the answer card in a `ScrollPane`, with a 4 px accent edge drawn as its own rounded `Region`, and the `Space` hint before the reveal. Below them is a row of flat buttons with key badges (Previous, Show answer / Next card, End round), which also serves as the hint row. The confirmation is an overlay over the Round content with "Cancel" (`Esc`) and an accent "End round" (`Enter`); a click on the backdrop cancels. `KeyBadge` shows `Left` / `Right` as `←` / `→`, in the overlay too.
- The answer is plain wrapped text (`answer-text` label); ticket 11 replaces it.

Facts later tickets depend on:

- Ticket 09 builds the View for `Screen.ROUND_SUMMARY` and declares its shortcuts. The history when it opens is `ROUND` on top of `SESSION_SETUP`, so its "Change materials" should go back twice (or open Session setup without calling `SessionSetupViewModel.open`, which clears the selection). "Again" can call `RoundViewModel.start` with a new `Round`.
- Ticket 11 replaces the `round-answer` label in `RoundView`.

Next: the screen was never seen on screen (AFK). The human should go through a Round in both modes and both colour modes and check the answer edge, the scrolling of a long answer, the confirmation overlay (the top bar stays clickable under it; the back button then just asks again) and the arrow badges. Open questions: should the last Card's button say "Finish" instead of "Next card"? Should the `Space` badge read "Spacja" in Polish? Should a long question scroll with the answer rather than stay fixed above it?

## Comments

- 2026-12-01, human, after going through Rounds by hand: the last Card's button says "Finish" ([13](13-round-finish-and-zoom.md)); the `Space` badge stays "Space" in Polish; a long question stays fixed above the scrolling answer, as built. Follow-ups from the same test: zoom ([13](13-round-finish-and-zoom.md)), arrow keys in the end-round confirmation ([14](14-arrow-keys-between-choices.md)), selecting and copying card text ([16](16-select-and-copy-card-text.md)).
