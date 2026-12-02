Type: task
Status: resolved
Session: 09b109dc-3092-4c48-99d6-2bb677c44f1e
Blocked by: 02, 04

# AI panel on the Round, with the Mnemonic

## Question

Build the AI panel on the Round as [AI panel look and feel](02-ai-panel-prototype.md) recorded it, and carry the first AI action, Mnemonic, end to end. The other three buttons are there, drawn as the prototype says, and do nothing until their tickets.

- **Which Model.** The Demo session ([Demo session on Home](03-demo-library-on-home.md)) uses `MockModel`; a normal Session uses `NoModel` (until [First configuration key: the Model connection](01-first-configuration-key.md) lets the configuration choose).
- **Collapsed and expanded.** `0` or a click on the bar toggles it. Connected, it starts expanded; disconnected, collapsed, and expanded it shows the "connect a Model" message with the buttons disabled. The choice is kept for the app run, not written to `state.properties`.
- **Actions.** `1` Ask, `2` Translate, `3` Mnemonic, `4` Condense, each a `Shortcut` listed in the Shortcut overlay and a key badge on its button. Enabled only when connected and the whole answer shows (after the Hint step with Hints on; `←` shows a Card's whole answer, so its actions are enabled).
- **AI results** live in one in-memory store per app run, keyed by Card, which the Round reads for the shown Card: they survive "Again", "New quiz" and `←`. A request keeps running when the user moves on and its result lands on its own Card. One pending request per AI action per Card: its button is disabled while it runs; other actions stay usable.
- **Loading.** The animation from ticket 02 runs while the shown Card has a pending request and stops when it has none, also when the user moves to a Card without one.
- **Error.** A failed request shows the short error on the panel with a retry for that action on that Card; moving to another Card and back still shows it until retried.
- **Mnemonic.** `3` asks the Model; the reply shows where ticket 02 placed it, and stays on that Card. When it lands on the shown Card, the Round glides to it as ticket 02 recorded. A second press when one exists does nothing (the button shows it is done).
- Calls run off the UI thread with the executor and `UiThread` that `App` already injects into `SessionSetupViewModel`.
- `GLOSSARY.md` gets **AI panel**, **AI action**, **AI results**, **Mnemonic**.

## Done when

- ViewModel tests, with a synchronous executor and a stub Model: collapsed and the message when disconnected, expanded when connected, `0` toggling; actions disabled before the whole answer and in the Hint step; the Mnemonic arriving on its Card; loading while pending and not on another Card; the result landing on the Card it was asked for after moving on; the result still there after `←` and after "Again"; one pending Mnemonic per Card; the error and the retry; the Demo session connected and a normal Session not.
- [backend-handoff.md](../backend-handoff.md) has the threading and the error handling as built.
- `CLAUDE.md` "Done" holds.

## Answer

The Round has the AI panel between the scroll area and the navigation row, and the Mnemonic works end to end against the Model port; Ask, Translate and Condense are drawn and keyed but do nothing.

- **`AiPanelViewModel`** (`viewmodel`, beside `RoundViewModel`) holds the AI results of the app run: a map from `Card` to its replies, pending AI actions and last failure. `App` builds one with `Model.none()` for normal Sessions, `Model.mock()` for the Demo session, and the `FxUiThread` and virtual-thread executor it now shares with Session setup. `RoundViewModel` takes it in its constructor, feeds it the shown Card and whether the whole answer shows (revealed and not in the Hint step), adds its Shortcuts (`0`, `1`-`4`) between Previous and the zoom keys, and exposes it as `ai()`.
- **`RoundViewModel.start` has a fourth argument, `demo`**: `SessionSetupViewModel.start()` passes its `demo` flag, and "Again" / "New quiz" keep it. That is how the Round knows its Model.
- **`AiAction`** is a public enum (`ASK`, `TRANSLATE`, `MNEMONIC`, `CONDENSE`) with its key; `run(AiAction)` returns at once for everything but `MNEMONIC`, so tickets 06-08 fill in their branch of `run` and `request` (which now always calls `Model.mnemonic`).
- **Collapsed or expanded** is kept per connection state for the app run: connected starts expanded, disconnected collapsed, and `0` flips the state of the current one.
- **Results on the Round.** `mnemonic()` and `mnemonicShown()` (only with the whole answer shown) drive the Mnemonic card under the answer card; the answer card and the Mnemonic card scroll together. `landings()` counts results that landed on the shown Card; the View's `Glide` animates the scroll to the Mnemonic card on each (260 ms, ease-both). Ticket 06 needs to make `Glide` choose the part per AI action (now it always glides to the Mnemonic).
- **Loading.** `loading()` is true while the shown Card has a pending request. `AiSweep` (View) draws the gradient sweep as an unmanaged rectangle over the panel, its three colours read from CSS through hidden probe rectangles (`-color-accent-emphasis` and the new app variables `-app-ai-cyan`, `-app-ai-violet`), and spins the gear; it fades in 180 ms and out 320 ms.
- **Errors.** Only `ModelException` is caught (Checkstyle `IllegalCatch` forbids `RuntimeException`); the panel shows a localized line per AI action (`ai.<action>.failed`), with the Model's message as its tooltip, a Retry and a dismiss button.
- **Not built from the prototype:** the accent border on a pending button (its "Working…" line is there), the flag chip's click and `Shift+2` (ticket 07), the tab bar and the chat card.
- Tests: `AiPanelViewModelTest` (the ticket's list, through the Round's keys with a stub Model and a queued executor), the demo Session connected in `HomeViewModelTest`, and the AI rows in the Round's overlay test. No TestFX test of the panel; the sweep and the glide were not seen running.

Next: an unchecked exception from a Model leaves its button "Working…" for the app run; either the human allows catching it at this one boundary (a Checkstyle suppression on `AiPanelViewModel`) or every adapter must map all failures to `ModelException`, as backend-handoff.md now says. The human's hand test should look at the sweep, the gear, the glide to the Mnemonic and the panel at 960 × 640, none of which a test covers. `ModelException` messages stay English in the tooltip.
