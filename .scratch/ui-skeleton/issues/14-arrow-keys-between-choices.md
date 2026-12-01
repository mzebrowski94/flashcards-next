Type: task
Status: resolved
Session: 3cea2974-105f-4613-9b43-11c2319362ae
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

## Answer

- **One implementation**: `viewmodel` `Highlight(start, choices)` holds the highlighted choice of a menu. `reset()` puts it on `start` (or the first enabled choice after it), `arrows(backKey, forwardKey)` is one `Shortcut` that moves it to the nearest enabled choice and stops at the ends, `run()` runs the highlighted choice, `on(i)` is its observable flag. A `Highlight.Choice` is an action plus an optional enabled check.
- **`Shortcut` action takes the keys pressed** (`Consumer<String>`, with a `Runnable` constructor kept for every existing caller), so both arrows sit in one Shortcut and the overlay lists them in one row: "Move the highlight" (`highlight.move`) and `Enter` "Run the highlighted choice" (`highlight.run`), PL "Przesuń wyróżnienie" / "Wybierz wyróżnioną opcję". `KeyBadge` shows `Up`/`Down` as ↑/↓.
- **Home**: `Up`/`Down` over New session, Resume (skipped while disabled) and Exit; starts on New session and resets each time Home opens. `newSessionHighlighted()`, `resumeHighlighted()`, `exitHighlighted()`.
- **End-round confirmation**: `Left`/`Right` over Cancel and End round; starts on End round at each `askToEnd`. `Enter` now runs the highlighted choice, so `Left` then `Enter` cancels. `cancelHighlighted()`, `endHighlighted()`.
- **Round summary**: `Left`/`Right` over Again / New quiz, Change materials, Main menu; starts on the first at each `show`. `Enter` runs the highlighted choice behind the same 500 ms guard from ticket 12; `1`, `R`, digits, `Esc` and clicks are unchanged. The overlay now lists `1 R` once, then the arrows and `Enter` rows at the end. `againHighlighted()`, `changeMaterialsHighlighted()`, `mainMenuHighlighted()`.
- **View**: `ui.shell` `HighlightOutline.show(button, flag)` binds the flag to the `:highlighted` pseudo-class (a bound property, since Views may not listen). `app.css` draws it as a 2px `-color-accent-emphasis` ring 4px outside the button (`-fx-border-insets: -4`), so the layout does not move; it uses the accent token, so it follows both colour modes.

Next: the screens were not seen (AFK). The human should check the accent ring on the Home menu rows, the confirmation buttons and the summary buttons in light and dark mode, including that it is not clipped around the Resume row (wrapped in a `StackPane` for its tooltip). The confirmation's End round button still shows the `Enter` badge while the highlight may sit on Cancel; the ticket asked for no new hint text, so it stays.
