Type: task
Status: resolved
Session: 62b0432e-7ec8-4a70-b8c2-2ec51e4b55b6
Blocked by: 05, 07

# Persist state and Resume session

## Question

Remember the user's state between runs and make Resume work.

- **File**: `state.properties` in the per-user app data directory: `%APPDATA%\Flashcards\` on Windows, `$XDG_CONFIG_HOME/flashcards/` (default `~/.config/flashcards/`) elsewhere. It is state, not configuration: ADR 0001 and `Config-Key:` do not apply. A missing or corrupt file means defaults, with no dialog.
- **What**: the language; the colour mode (light or dark; with no stored value the system scheme decides); the window's size, position and maximised flag (a position off every screen falls back to centred); the Session: Library path, selected Decks as paths relative to the Library, mode, shuffle, Quiz count.
- **When**: the Session when a Round starts, the language and the colour mode when they change, the window when the app closes.
- **Resume** (Home, `2`): enabled when a stored Session's Library folder exists. Otherwise disabled, with the reason as tooltip: no previous Session, or the folder is gone (with its path). Resume opens Session setup on the Library, rescanned, with the stored selection restored for Decks still present, and the mode, shuffle and count restored.
- Home's "Last session" card shows the stored Session (Library name and path, mode) or why there is none.
- "New session" and "Change folder" start the chooser in the parent of the last Library.

## Done when

- Tests show: a round trip of every stored value; a corrupt file giving defaults; Resume restoring a Session with a removed Deck dropped and a new Deck unselected; Resume disabled with each reason.
- `CLAUDE.md` "Done" holds.

## Answer

- `viewmodel` port `StateStore` (`load()`, `save(StoredState)`) with the records `StoredState` (language, colour mode, `WindowPlacement`, `Session`; null where nothing is stored; `StoredState.NONE`), `Session` (Library path, Deck paths relative to it, `Mode`, shuffle, Quiz count) and `WindowPlacement` (x, y, width, height of the normal window, maximised).
- `ShellViewModel(locale, scheme, quit, store)` loads the state once: a stored language or colour mode wins over the system, and only a change is saved, so with nothing stored the system keeps deciding. The 3-argument constructor stores nothing (the existing tests use it). `rememberSession` / `stored()` are package-private for the ViewModels; `window()` / `rememberWindow` are public for `App`.
- `SessionSetupViewModel.start` saves the Session before the Round starts; `resume(Session)` restores mode, shuffle and count, opens Session setup and rescans, checking only the stored Decks still present.
- `HomeViewModel`: Resume (`2` and the button) is enabled when the stored Library folder is a directory, rechecked whenever the screen changes; the reason and the "Last session" card say "no saved session" or "the folder is gone: <path>"; the card otherwise shows `<name> · <mode>` over the path. "New session" starts the chooser in the parent of the stored Library.
- `ui` `StateFile` (in the composition-root package, since it maps `core` `Mode`) writes `state.properties` to `StateFile.location(os, env, home)`: `%APPDATA%\Flashcards\` on Windows, `$XDG_CONFIG_HOME/flashcards/` or `~/.config/flashcards/` elsewhere. Any unreadable or partly invalid file loads as `StoredState.NONE`; a failed save is logged (`System.Logger`) and the app goes on.
- `App` places the window from the stored placement (centred when it touches no screen), tracks the non-maximised bounds and saves them in `stop()`. `AppTest` now gets a `StateFile` in a temp directory, so tests never touch the user's file.
- "Change folder" already started in the parent of the open Library, which is the last Library the user picked; left as it was.

Next: the Resume tooltip is installed with an empty text while Resume is enabled; check in the running app whether JavaFX shows an empty popup, and if so let the View install the tooltip only while a reason exists (needs a ViewModel `ObservableBooleanValue hasResumeReason` the View can bind to). Saving the window only in `Application.stop()` loses it when the JVM is killed; fine for now.

## Comments

- 2026-12-01, human: the Resume tooltip looks fine in the running app; the proposed `hasResumeReason` is not needed.
