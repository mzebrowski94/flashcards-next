Type: task
Status: ready-for-agent
Blocked by: 12

# Arrow keys between menu choices

## Question

The human wants to move between the choices of a menu with the arrow keys, not only press their digits. Three places:

- **Home**: `Up` / `Down` move between New session, Resume (skipped while disabled) and Exit.
- **End-round confirmation** on the Round screen: `Left` / `Right` move between Cancel and End round.
- **Round summary**: `Left` / `Right` move between Again / New quiz, Change materials and Main menu.

In each place one choice is highlighted, and `Enter` runs the highlighted choice. The highlight starts on the choice `Enter` runs today, so nothing changes for a user who never presses an arrow: Home's first enabled choice, End round, Again / New quiz (with the Enter guard from [Round summary: back to Session setup, a short Enter guard, Decks covered up front](12-round-summary-follow-ups.md)). The highlight stops at the ends; it does not wrap. Digits, `Esc` and clicks work as before.

The highlight lives in the ViewModels, so tests see it; the three places share one implementation. The View shows it as a clear accent outline on the button, in both colour modes. No new hint text on the screens: the shortcut overlay lists the arrows once per screen.

## Done when

- ViewModel tests show, for each place: the starting highlight, the arrows moving it and stopping at the ends, Home skipping a disabled Resume, and `Enter` running the highlighted choice.
- `CLAUDE.md` "Done" holds.
