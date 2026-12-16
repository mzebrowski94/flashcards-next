Type: task
Status: ready-for-agent
Blocked by: 19, 21

# Settings: reach it and Save

## Question

The Settings screen of [Settings screen](11-settings-screen.md) (layout B, its wording in both languages as written there), without the API key and the Model list:

- `Screen.SETTINGS` titled "Settings" / "Ustawienia"; five ways in: the Home row `4` (Exit moves to `5`), the top-bar gear (hidden on Settings), `Ctrl+,` from any screen, the button in Home's toast, "Open Settings" in the disconnected AI panel; the new `home.modelConfig.text` and `ai.connectHint`.
- The header and active line; the Provider list (Off, Ollama, Anthropic, OpenAI-compatible; no `mock`) with the in-use tick and its "In use · <name>" line, but no key states yet; the detail panel with Address, Model (an editable field for now), Timeout, the Off text.
- Switching the Provider resets the address and the name. Save builds a `ModelConfig`, runs the `core` check (each refused field marked, "Nothing saved: fix the marked fields."), writes through [Writing the configuration](21-writing-the-configuration.md)'s port, then applies the `Function<ModelConfig, Model>` and swaps `AiPanelViewModel`'s session Model ([Model module and its fence](04-model-module-and-fence.md)); a failed write swaps nothing and shows the path. "Saved. …" stays on the screen; "Save and use <Provider>" when the Provider changes.
- A file that did not bind at start: the banner, the defaults in the fields, and Save removes the banner and Home's toast.
- Leaving with changes (`←`, `Esc`) asks "Discard the changes?"; `Ctrl+S` saves; both in the Shortcut overlay.

## Done when

- ViewModel tests, each on what the View shows: the five ways in; the reset on a Provider switch; each refusal; a Save that writes then swaps (a Session's AI panel turns connected, a running request lands on the old Model); a failed write that keeps the form and swaps nothing; the banner and its removal; the leave question and Discard; the Save label.
- Hand check by the human against the screenshots linked from [Settings screen](11-settings-screen.md), light and dark.
- `CLAUDE.md` "Done" holds.
