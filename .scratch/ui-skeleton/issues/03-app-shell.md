Type: task
Status: ready-for-agent
Blocked by: 01, 02

# App shell: window, top bar, screen navigation and PL/EN

## Question

Build the frame every screen lives in.

- **Window**: opens at 1200×760, capped at 85% of the primary screen's visual bounds, centred, not maximised; minimum 960×640. The user can maximise it.
- **Theme**: AtlantaFX Nord Light and Nord Dark and the tokens from the answer of [Look and feel of the shell, home and session setup screens](02-look-and-feel-prototype.md), the tokens as looked-up colours and variables in one app stylesheet.
- **Top bar**: left the back button (hidden on Home, same action as `Esc` on the screen) and the app name ("Fiszki" / "Flashcards"); centre the current screen's title; right the `?` button (wired in ticket 04), the light/dark toggle and the PL and UK flags as the prototype decided. Clicking a flag switches the language live; clicking the sun or the moon switches the colour mode live.
- **Navigation**: one window, screens swapped in the content area below the bar, driven from the ViewModel layer. Home is a placeholder until ticket 05.
- **i18n**: PL and EN resource bundles; the current language is a ViewModel property the Views bind to, so the open screen rebinds without a restart. First start: Polish when the system locale's language is `pl`, English otherwise. `Ctrl+L` toggles it. Persisting the choice is ticket 10.
- **Colour mode**: light or dark, a ViewModel property; the View swaps the user-agent stylesheet and the accent values. First start: the system colour scheme (`Platform.getPreferences().getColorScheme()`, read in `ui` behind a port). `Ctrl+D` toggles it. Persisting the choice is ticket 10.
- The existing `MainView` and `MainViewModel` give way to this; read their history first.

## Done when

- ViewModel tests show: switching language changes the title and the bar's texts; the back button is hidden on Home and shown on another screen; going back returns to the previous screen; the first colour mode follows the reported system scheme and toggling switches it.
- `CLAUDE.md` "Done" holds.
