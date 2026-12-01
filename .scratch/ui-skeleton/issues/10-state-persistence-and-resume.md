Type: task
Status: blocked
Session: 5f0f1225-4032-40bd-a3a5-6b8320553a67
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

## Comments

- 2026-12-01, AFK runner: blocked. The AFK session ended (success, 1 turns) without a commit that resolves the ticket, so the runner blocked it. Its output is in .claude/worktrees/afk-ui-skeleton/target/afk/10-state-persistence-and-resume.json.
