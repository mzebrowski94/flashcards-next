Type: task
Status: ready-for-agent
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
