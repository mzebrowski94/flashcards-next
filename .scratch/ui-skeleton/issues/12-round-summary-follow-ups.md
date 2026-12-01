Type: task
Status: resolved
Session: 3a9e166e-7d93-48e8-b639-42a807ef0f9e
Blocked by: 09

# Round summary: back to Session setup, a short Enter guard, Decks covered up front

## Question

The human finished Rounds by hand and decided three changes to the summary from [Round summary screen](09-round-summary.md).

- **Back button**: the top-bar back button on the summary opens Session setup with the selection kept, the same as `2` "Change materials". `Esc` and `3` still open Home.
- **Enter guard**: `Enter` moves through a Round and also means "Again" / "New quiz" on the summary, so one press too many past the last Card starts a new Round. For about half a second after the summary opens, `Enter` does nothing. `1`, `R` and a click are not guarded. Measure the time with an injected `InstantSource`, as `RoundViewModel` does. The half second is a constant, not configuration.
- **Decks covered up front**: the human finds the Decks covered too easy to miss. Make the panel the summary's main content: the Deck name at reading size and bold, its Category path muted before it, and at the right of each row the number of this Round's Cards from that Deck as a count pill (the style of the tree's counts). The order stays as it is: the order the Round first shows each Deck.

## Done when

- ViewModel tests show: the back button opening Session setup with the selection kept, `Esc` still opening Home; `Enter` ignored right after the summary opens and starting the next Round after the guard; `1` working at once; each Deck covered with its Card count, in the Round's order.
- `CLAUDE.md` "Done" holds.

## Answer

- **Back button**: `RoundSummaryViewModel` declares `changeMaterials` as the summary's back action, so the top-bar back opens Session setup with the selection kept, and its back then goes to Home. `3` and `Esc` still open Home.
- **Enter guard**: `RoundSummaryViewModel(shell, clock)` now takes an `InstantSource` (`App` passes the same `Clock.systemUTC()` as `RoundViewModel`) and notes the instant in `show`. `Enter` is its own `Shortcut` and starts the next Round only once `ENTER_GUARD` (500 ms, a constant) has passed; `1`, `R` and the button run `again()` at once. The overlay therefore lists `1 R` and `Enter` as two rows with the same "Again" / "New quiz" label.
- **Decks covered up front**: `decks()` returns `CoveredDeck(categoryPath, name, cardCount)` records, one per Deck in the order the Round first shows it; `categoryPath` is joined with ` › ` (empty at the Library top), `cardCount` is the tree's localized "N cards" and follows the language. `RoundSummaryView` puts the Decks panel first, above the stat tiles; each row is the muted path with a trailing ` ›`, the bold Deck name at 17px (the answer's reading size) and a `count-pill` on the right.
- Tests that pressed `Enter` on a just-opened summary now press `1` (row in `docs/workflow.md`).

Next: the screen was not seen (AFK). The human should check the Decks panel above the stat tiles in both colour modes, that the half second feels right after a fast `Enter` past the last Card, and the two overlay rows for "Again". Ticket 14 (arrow keys between the buttons, `Enter` runs the highlighted one) should route its `Enter` through the same guard.
