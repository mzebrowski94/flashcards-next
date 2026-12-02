# UI skeleton

## Destination

A working end-to-end UI skeleton on `main`: from the Home screen the user picks a Library folder, selects Categories and Decks in a tree, chooses Review or Quiz mode, goes through a Round card by card (question first, answer on the next press), and lands on a Round summary. Resume reopens the last Session from disk, rescanned. PL/EN and light/dark mode switch live, every action has a keyboard shortcut. Cards are read with a provisional card format that later work replaces.

## Notes

- **Execution override.** This map carries implementation, not only decisions. `Status: ready-for-human` tickets are HITL and are worked with the human through `/wayfinder`. `Status: ready-for-agent` tickets are implementation tickets for `/afk`. Each ticket body is its spec. HITL tickets unblock the build.
- **Product language.** Library (the folder the user picks), Category (a folder inside it, any depth), Deck (one `.md` file holding Cards), Card (one question and its answer), Session (a Library, the selected Decks, the mode and its options; what Resume reopens), Round (one pass through a set of Cards; "Again" and "New quiz" start a new Round in the same Session), Review mode, Quiz mode. Each term goes into `GLOSSARY.md` in the commit that first uses it. UI words: PL "kategoria", "zestaw", "Powtórka", "Quiz"; EN "category", "deck", "Review", "Quiz". App display name: "Fiszki" / "Flashcards" (working name, through i18n).
- **Visual design.** Follow the design tokens in the answer of [Look and feel of the shell, home and session setup screens](issues/02-look-and-feel-prototype.md). Modern, large buttons, a muted palette with one strong accent, and it must not look like a file explorer. Light and dark mode; the first start follows the system colour scheme.
- **i18n.** Every user-visible string comes from the PL and EN resource bundles; no literal UI text in code. Switching language rebinds the open screen live, without a restart.
- **Keyboard.** Every screen declares its shortcuts; buttons that have one show it as a key badge. Menu choices use digits, not letters, since letters change with the language. Plain keys (digits, Space) do not fire while a text field has focus. The table:

  | Where | Keys |
  |---|---|
  | Global | `F1` or `?` shortcut overlay, `Ctrl+L` toggle language, `Ctrl+D` toggle light/dark mode, `Ctrl+Q` quit |
  | Home | `1` New session, `2` Resume session, `3` Exit, `↑`/`↓` move the highlight, `Enter` runs the highlighted choice; `Esc` does nothing |
  | Session setup | `↑`/`↓` move in the tree, `Space` toggles a node, `→` to the mode panel and `←` back, in the mode panel `↑`/`↓` move and `Space` chooses a mode or flips Shuffle or Hints, `Ctrl+A` select all, `Ctrl+Shift+A` deselect all, `Tab` between panels, `1` Review, `2` Quiz, `Enter` or `Ctrl+Enter` Start, `Ctrl+O` change folder, `F5` rescan, `Esc` back to Home |
  | Round | `Space`, `Enter` or `→` reveal the answer (with Hints on, first the Hint, then the whole answer), then next card; `←` previous card (shown revealed); `-`/`+` zoom the question and answer; `Esc` end the Round after a confirmation (`←`/`→` move the highlight, `Enter` runs it, `Esc` cancels) |
  | Round summary | `1`, `Enter` or `R` Again / New quiz (`Enter` ignored for half a second after opening), `2` Change materials, `3` or `Esc` Main menu, `←`/`→` move the highlight and `Enter` runs it; the back button opens Session setup |

- **Testing.** AFK sessions cannot see the UI: ViewModel tests cover what a user sees; headless TestFX only where the View wiring itself is the risk. Fixtures are small synthetic `.md` files under `src/test/resources`. The human's samples in `temp/` are gitignored and stay local.
- **State, not configuration.** `state.properties` in the per-user app data directory holds state; ADR 0001 and `Config-Key:` do not apply to it.
- **Dependencies.** The root `pom.xml` is guarded, so a new dependency is added only in a HITL ticket.

## Decisions so far

<!-- the index: one line per closed ticket, enough to judge relevance, then zoom the link for the detail the ticket holds -->

- [Add Ikonli and commonmark-java dependencies](issues/01-add-ui-dependencies.md): Ikonli 12.4.0 (javafx + Material 2 pack) and commonmark 0.33.0 are on the `ui` classpath
- [Look and feel of the shell, home and session setup screens](issues/02-look-and-feel-prototype.md): Nord Light and Dark with an Indigo accent, Home as a split layout, Session setup as a tree, Round as wide cards; dark mode toggled in the top bar
- [Library scan and provisional card parser](issues/06-library-scan-and-card-parser.md): `core` `LibraryScanner.fileTree(CardFormat.provisional(), locale).scan(root)` returns ordered Categories, Decks, Cards (each with Deck name and Category path) and the unreadable files
- [App shell: window, top bar, screen navigation and PL/EN](issues/03-app-shell.md): `ShellViewModel` drives screens with back history, language (PL/EN bundles in `viewmodel`) and colour mode; `ShellView` top bar; tokens in `ui` `app.css` with `.root:dark`
- [Keyboard shortcuts: per-screen bindings, key badges and help overlay](issues/04-keyboard-shortcuts.md): screens declare `Shortcut`s to `ShellViewModel.declareShortcuts`; `App` key filters call `press(keys, typing)`; `KeyBadge` in `ui.shell`; `F1`/`?` overlay
- [Home screen](issues/05-home-screen.md): `HomeViewModel` with the `LibraryChooser` port opens `SessionSetupViewModel.open(library)`; Resume disabled with its reason; `ShellView` takes the screen Views from `App`
- [Session setup screen](issues/07-session-setup-screen.md): `SessionSetupViewModel` scans off the UI thread, keeps Deck selection by relative path on rescan, and starts a `core` `Round` (`Round.review` / `Round.quiz` with an injected `RandomGenerator`) on the placeholder `RoundViewModel`
- [Round screen for Review and Quiz](issues/08-round-screen.md): `RoundViewModel` reveals then advances, `Left` shows the previous Card revealed, `Esc`/back ask before returning to Session setup, past the last answer opens `Screen.ROUND_SUMMARY`; `ShellViewModel.declareTitle`/`declareBack`
- [Round summary screen](issues/09-round-summary.md): `RoundSummaryViewModel` shows mode, Card count, `mm:ss` from an injected `InstantSource` and Decks covered; `RoundViewModel.start(Supplier<Round>)` lets "Again" / "New quiz" draw the next Round; `ShellViewModel.open` of a screen in the history drops back to it
- [Persist state and Resume session](issues/10-state-persistence-and-resume.md): `viewmodel` `StateStore` port with `StoredState` / `Session` / `WindowPlacement` records, `ui` `StateFile` in the per-user app data dir; `ShellViewModel` loads and saves, `SessionSetupViewModel.resume(Session)`, Home enables Resume when the Library folder exists
- [Render Markdown in card answers](issues/11-markdown-answers.md): `ui.shell` `AnswerMarkdown.blocks` maps commonmark to flat `AnswerBlock`s (kind, list depth, marker, styled `Span`s), `AnswerText` renders them in `RoundView`; anything unsupported falls back to plain text
- [Round summary: back to Session setup, a short Enter guard, Decks covered up front](issues/12-round-summary-follow-ups.md): summary back opens Session setup; `RoundSummaryViewModel(shell, clock)` ignores `Enter` for 500 ms after opening (its own `Shortcut`); `decks()` gives `CoveredDeck(categoryPath, name, cardCount)`, shown first with a count pill
- [Round screen: "Finish" on the last Card, zoom for question and answer](issues/13-round-finish-and-zoom.md): `nextText` reads "Finish" on the last answer; `ShellViewModel` keeps the Zoom (70-200 %, `StoredState.zoomPercent`, `zoom=` in `state.properties`), top-bar buttons on `Screen.ROUND` only, `-`/`+` on the Round; `AnswerText(markdown, scale)` sizes spans in px since `Text` em ignores the parent
- [Arrow keys between menu choices](issues/14-arrow-keys-between-choices.md): `viewmodel` `Highlight` (reset, `arrows(back, forward)` as one `Shortcut`, `run`, `on(i)`) on Home, the end-round confirmation and the summary; `Shortcut` actions receive the keys pressed; `ui` `HighlightOutline` sets `:highlighted`, an accent ring in `app.css`
- [Session setup by keyboard: Space in the tree, arrows between panels](issues/15-session-setup-by-keyboard.md): the tree takes `Space` in an event filter, since `TreeViewBehavior` deselects first; `Shortcut` has an `active` condition; `SessionSetupViewModel.modePanel()` and a `Highlight` over the mode panel, `Right`/`Left` switch panels; `ui` `PanelFocus` keeps the focus and `modePanel` in step
- [Select and copy the question and the answer](issues/16-select-and-copy-card-text.md): `ui.shell` `PlainText` maps a range over the answer's blocks to plain text (rows on their own lines with markers), `SelectableFlow` draws `TextFlow.getRangeShape` behind each block, `TextSelection` drags, double-clicks words and copies on `Ctrl+C`; the question is now a `Text` rebuilt per Card
- [A subtle Highlight ring that does not move the layout](issues/17-subtle-highlight-ring.md): `:highlighted` is a 1px `-app-highlight-ring` plus an `-app-surface` gap as background layers at insets -3/-2, per kind at the end of `app.css`; containers set `-app-surface`; the tree's selected row fades without focus
- [End-round confirmation: the accent follows the Highlight](issues/18-confirmation-accent-follows-highlight.md): `HighlightOutline.showWithAccent` swaps `Styles.ACCENT` / `Styles.FLAT` with `:highlighted` on the end-round confirmation and the Round summary buttons; only colours change, nothing moves
- [Hints option in Session setup](issues/19-hints-option-in-session-setup.md): `Session.hints` / `hintWords` (default 4, 1-20, `session.hints` / `session.hintWords`, optional in old state files); an Options section with a Hints `ToggleSwitch` and a words field in the mode panel's `Highlight`; `PanelFocus.Field` per text field
- [Hints in the Round: the first words first](issues/20-hints-in-the-round.md): `RoundViewModel.start(rounds, hints, hintWords)` adds a Hint step (`hintShown()`) between question and whole answer; `AnswerBlock.hint(words)` splits spans into shown and hidden, `AnswerText` draws hidden spans with `answer-hidden` (opacity 0) so nothing moves, selection covers shown words only

## Not yet specified

- The final card format. It will change with later features (AI among them); the provisional parser is then replaced behind its port.
- A "How to prepare your files" screen for an empty Library. It describes the card format, so it waits for the final one.
- Watching the Library while the app is open, beyond the rescan on entry and `F5`.
- More than one remembered Session (a recent Libraries list on Home).
- Resuming in the middle of a Round.

## Out of scope

- A Settings screen (default quiz size and the like) and an About dialog. Dark mode itself moved into scope with [Look and feel of the shell, home and session setup screens](issues/02-look-and-feel-prototype.md), toggled from the top bar.
- Recording answers or scores, spaced repetition, any AI feature.
- Renaming the `projectf` packages and Maven coordinates, rewriting the README.
- Packaging and installers.
