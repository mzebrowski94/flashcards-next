Type: task
Status: ready-for-agent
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
