Type: task
Status: ready-for-agent
Blocked by: 07

# Round screen for Review and Quiz

## Question

Build the screen where the user goes through a Round's Cards.

- **Top area**: the current Card's breadcrumb "Category › Deck", its position "12 / 48" and a thin progress bar.
- **Card**: the question large and centred. `Space`, `Enter` or `→` reveals the answer below a divider, the question staying visible; with the answer shown, the same keys go to the next Card. `←` goes to the previous Card, shown with its answer revealed; on the first Card it does nothing. Mouse buttons "Show answer" / "Next" and "Previous" do the same. No flip animation.
- The answer is plain wrapped text for now (Markdown in ticket 11); long content scrolls.
- `Esc` or the back button asks for confirmation (`Enter` ends the Round, `Esc` cancels); ending returns to Session setup with the selection kept.
- Past the last Card's answer, the next press shows the Round summary (a placeholder until ticket 09).
- Both modes use this screen; only the title differs (Review / Quiz).

## Done when

- ViewModel tests show: the reveal-then-next sequence, going back showing the answer, nothing happening on `←` at the first Card, position and breadcrumb following the Card, the confirmation, and the summary after the last Card.
- `CLAUDE.md` "Done" holds.
