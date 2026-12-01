Type: task
Status: blocked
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

## Comments

- 2026-12-01, AFK runner: blocked. The AFK session ended (success, 24 turns) without a commit that resolves the ticket, so the runner blocked it. Its output is in .claude/worktrees/afk-ui-skeleton/target/afk/08-round-screen.json.
- 2026-12-01, AFK runner: the diff is in the stash "afk blocked: .scratch/ui-skeleton/issues/08-round-screen.md".
