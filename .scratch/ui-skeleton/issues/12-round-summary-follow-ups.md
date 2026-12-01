Type: task
Status: ready-for-agent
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
