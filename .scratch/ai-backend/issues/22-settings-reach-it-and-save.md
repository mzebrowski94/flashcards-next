Type: task
Status: resolved
Session: 5b9166bf-5111-41b8-a43f-29125f1e34f1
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

## Answer

Built by AFK (2026-12-16). The Settings screen without the API key, the Model list and Test connection (those are [Settings: the API key](23-settings-the-api-key.md) and [Settings: Model list and Test connection](24-settings-model-list-and-test-connection.md)).

- **Reaching it.** `Screen.SETTINGS` ("Settings" / "Ustawienia"). `ShellViewModel.openSettings()` is the one way in: the Home row `4` (`HomeViewModel.settings()`, Exit moved to `5`, the Highlight has five choices), the top-bar gear (`settingsVisible()` hides it on Settings, tooltip "Settings (Ctrl+,)"), the global Shortcut `Ctrl+,` ("Open Settings" in the overlay; `App.pressedKeys` names the comma `,`), the accent "Settings" button in Home's toast, and "Open Settings" in the AI panel's disconnected message (`AiPanelViewModel.openSettings()`). `home.modelConfig.text` and `ai.connectHint` now point to Settings.
- **`SettingsViewModel`** (`viewmodel.shell`) holds the form (`provider`, `address`, `name`, `timeout` as text) over the `ModelConfig` the file and the running app hold. Opening the screen fills the form from that `ModelConfig` and clears the result, the marks and the question. The Provider list is `rows()`, one `ProviderRow` per Provider (Off, Ollama, Anthropic, OpenAI-compatible; no `mock`) with a lower-case `key` the View maps to an icon, so Views stay off `core`. A row's captions: the Provider in use gets "In use · <name>" ("In use" for Off), Off "AI actions are off", Ollama "No key needed"; Anthropic and OpenAI-compatible have no key line yet. `choose(Provider)` resets the address and the name (blank address = the Provider's default, shown as prompt text).
- **Save** (`Ctrl+S`, the footer button): a `ModelConfig` from the form, `ModelConfig.refusedKeys()` (new in `core`, the per-field form of `check()`, which now throws from it) plus the timeout (whole seconds above 0) mark each refused field and show "Nothing saved: fix the marked fields."; else `ConfigStore.save`, which `App` builds as `config.write(ConfigBinder.properties(saved))`. A `ConfigException` shows "<its message>. Nothing changed.", whose message names the path, and swaps nothing. After a write: the banner and Home's toast go, the `Function<ModelConfig, Model>` builds the Model, and `AiPanelViewModel.useSessionModel` swaps it in (at once in a normal Session, not in the Demo session; a request already running keeps the Model it asked). "Saved. AI actions now use <name> on <Provider>." / "Saved. AI actions are off." stays on the screen. The label reads "Save and use <Provider>" when the chosen Provider is not the one in use, except for Off, which keeps "Save".
- **`App`'s function** turns `MissingKeyException` into `Model.none()` and Home's no-key toast, so a saved Anthropic without a key is written but stays disconnected until ticket 23 refuses that Save.
- **A file that did not bind**: `App` starts the form from the bundled defaults (`ConfigBinder.bind(ModelConfig.class, new Properties())`) and calls `warnUnreadFile(path, message)`: the banner "<file name> could not be read", the binder's message, "The fields show the defaults; Save replaces the model.* lines." and the path. A file that binds but fails `check()` shows its values with no banner; Home's toast covers it.
- **Leaving**: `←` (the top-bar back, through `declareBack`) and `Esc` leave, or ask "Discard the changes?" when the provider, address, name or timeout differ from the file; `Esc` on the question keeps editing; Discard resets and leaves.
- **View**: `SettingsView` (layout B, compacted: no Test connection, no key field, no cloud line). Pseudo-classes bind through the new `PseudoState` (the `HighlightOutline` pattern), since `VIEWS_DO_NOT_LISTEN` forbids `subscribe`. Styles: `icon-success`, `icon-warning` and `settings-*`.
- **Tests**: `SettingsViewModelTest` (the five ways in, the list and the reset, each refusal, write then swap with a running request landing on the old Model, a failed write, the banner and its removal, the leave question and Discard, the Save label and the overlay); `ModelConfigTest` for `refusedKeys`; `AppTest` for `Ctrl+,` and the Home row ring; the Home and Shell tests for the new row and Shortcut.
- **Not done here**: the hand check against the screenshots, light and dark, is the human's.

Next: The "Keep editing" button is not focused when the question appears: a View may not `subscribe`, and moving focus needs a reaction; a `FocusWhen` property like `PseudoState` would do it if the human wants it. Keys of `ProviderRow` are the lower-cased constant names (`openai_compatible`), not the configuration spelling (`openai-compatible`), which is still private to `ConfigBinder`. Ticket 23 adds the key states to `SettingsViewModel.captions`, the key field and the Anthropic refusal (`refusedKeys` is the place for a key check that needs the store, or the ViewModel adds it as it does the timeout). Ticket 23 is better started in a fresh session: "Work `.scratch/ai-backend/issues/23-settings-the-api-key.md` with `/afk-ticket`; `SettingsViewModel` and `ProviderRow` from ticket 22 are the base."
