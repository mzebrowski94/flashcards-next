Type: task
Status: ready-for-agent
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
