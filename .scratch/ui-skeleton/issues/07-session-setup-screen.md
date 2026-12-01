Type: task
Status: resolved
Session: 6c394235-18e0-4aad-9107-1b3e2425098e
Blocked by: 05, 06

# Session setup screen

## Question

Build the screen where the user picks materials and a mode, per the prototype.

- **Header**: the Library path (with its caption), "Change folder" (`Ctrl+O`, the chooser from ticket 05) and "Refresh" (`F5`).
- **Tree** (left and centre, about two thirds of the width): Categories and Decks with tri-state checkboxes and the card count of each node. Checking a Category checks everything below it; a partly checked Category shows the indeterminate state. A new Library starts with nothing selected. Above the tree, in its header: "Select all" (`Ctrl+A`) and "Deselect all" (`Ctrl+Shift+A`). The summary ("Wybrano 6 zestawów · 57 kart" / "6 decks selected · 57 cards", with Polish plural forms) sits in the mode panel above Start.
- **Mode panel** (right): two large selectable cards. Review (`1`, selected by default) with a description and a "Shuffle" toggle. Quiz (`2`) with a description, presets 10 / 20 / 50 / All and a number field clamped to 1 and the number of selected Cards.
- **Start** (`Enter`, `Ctrl+Enter`, accent): enabled once at least one Card is selected; when disabled it says why. It starts a Round: Review takes every selected Card in tree order, shuffled when the toggle is on; Quiz draws N distinct random Cards. The random source is injected, so tests are deterministic. The Round screen is a placeholder until ticket 08.
- **Scan**: on entering the screen and on `F5`, off the UI thread through the `UiThread` port, with a loading indicator. A rescan keeps the selection of Decks still present (by path relative to the Library) and drops the rest.
- **States**: a Library with no Cards shows an empty state with "Change folder"; unreadable files show as a non-blocking notice listing them.
- `Esc` and the back button return to Home.

## Done when

- ViewModel tests show: checking a Category updates its children, the indeterminate state and the summary; select all and deselect all; when Start is enabled and its reason when not; the Quiz count clamped; Review order with and without shuffle; Quiz drawing N distinct Cards; a rescan keeping surviving selections and dropping removed Decks; the empty and error states.
- `GLOSSARY.md` has Session, Round, Review mode and Quiz mode.
- `CLAUDE.md` "Done" holds.

## Answer

- `core` `dev.projectf.core.round`: `Mode` (`REVIEW`, `QUIZ`) and the record `Round(mode, cards)`. `Round.review(cards, shuffled, random)` keeps the given order or shuffles it; `Round.quiz(cards, count, random)` shuffles and takes the first `count` (all of them when there are fewer). The random source is a `java.util.random.RandomGenerator`; `App` passes `new Random()`, tests a seeded one.
- `viewmodel.shell.SessionSetupViewModel(shell, scanner, chooser, uiThread, background, random, round)`: `open(library)` clears the selection, shows the screen and scans; `rescan()` (`F5`) keeps the Decks whose path relative to the Library is still there. The scan runs on the `background` `Executor` (`App`: a virtual-thread executor) and its result comes back through `UiThread`; a result from an older scan than the latest is dropped. `changeFolder()` (`Ctrl+O`) asks the `LibraryChooser` with the Home title, starting in the parent of the current Library. `shortcuts()` declares `Ctrl+A`, `Ctrl+Shift+A`, `1`, `2`, `Enter`/`Ctrl+Enter`, `Ctrl+O`, `F5`, `Esc` (opens Home). `Space` and the arrows are the tree's own keys and are not in the overlay.
- `TreeRowViewModel`: one Category or Deck row with `checked`, `indeterminate`, `countText` and `toggle()`. Only Deck rows hold selection; Category states are recomputed from them after every change.
- Start's state is one binding, `startReason()`: "Reading the folder", "Select at least one deck", or in Quiz mode with an empty field "Enter the number of quiz cards"; empty means enabled. The View shows it under Start and as a tooltip.
- Quiz count: the field's text is `quizCount()`, bound both ways; the View's `TextFormatter` filter asks `quizCountAfterTyping(text)`, which clamps to 1 and the selected Cards and keeps the old text for anything that is not a number. The presets set the same text (clamped), and "All" sets the number of selected Cards; a preset is highlighted when the text equals it. The default is 20. When the selection shrinks below the typed number, the text stays and the Quiz draws all selected Cards.
- `ShellViewModel.count(key, n)` picks `key.one` / `key.few` / `key.many` with `Language.pluralForm(n)` (Polish rules; English uses `one` and `many`), and `format(key, args...)` fills `MessageFormat` placeholders, so bundle texts read through `format` must not contain a single `'`.
- Unreadable files are listed by their path relative to the Library, without the core reason, which is English text.
- `RoundViewModel` is the placeholder for ticket 08: `start(Round)` opens `Screen.ROUND` and exposes the Round's `questions()`; `ui.shell.RoundView` lists them.
- `ui.shell.SessionSetupView` follows the "A Tree" prototype: a `TreeView` with `TreeRowCell` (a checkbox that only asks the row to toggle, the name, a count pill; Categories bold through the `:category` pseudo-class), `Space` toggles the selected row, mode cards are a header button plus their options, and the chosen card and quiz pill are styled by a bound inline style that uses the looked-up accent colours.
- `GLOSSARY.md` has Round, Review mode and Quiz mode (Session was already there).

Facts later tickets depend on:

- Ticket 08 replaces `RoundViewModel`'s placeholder; `Round.mode()` gives the title. Ending a Round returns to Session setup with the selection kept, which holds as long as nobody calls `open`.
- Ticket 10 stores the Session: Library path (`libraryPath()`), selected Deck paths relative to the Library (rows know them; `rescan` already restores by that key), mode, `shuffle()`, `quizCount()`.

Next: the screen was never seen on screen (AFK); the human should open a Library and check the tree rows and pills, the mode cards (a click anywhere on a card chooses it, also on the shuffle switch), the quiz field's clamping while typing and the Start reason. The scan orders names with `Locale.getDefault()`, not the UI language. The unreadable notice drops the core reason; a reason enum in core would let it be translated.
