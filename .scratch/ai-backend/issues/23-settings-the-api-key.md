Type: task
Status: resolved
Session: 328241d1-0556-4499-8419-0f4f13b23961
Blocked by: 20, 22

# Settings: the API key

## Question

The key parts of [Settings screen](11-settings-screen.md), with the rules of [Where the key lives](07-where-the-key-lives.md):

- The Provider list's key lines: "Key stored (…ab12)", "Key from the environment", "No key yet", "No key (optional)", "No key needed".
- The API key field for Anthropic and OpenAI-compatible: stored (the row with Replace and Delete; Delete removes the entry at once), from the variable, none, no credential store (disabled, the variable line). A typed key is saved to the store on Save, after the `model.*` lines and before the swap; a failed store write swaps nothing. Anthropic with no key refuses Save. A typed key counts as a change for the leave question and resets on a Provider switch.
- The cloud line for Anthropic and OpenAI-compatible.

## Done when

- ViewModel tests (fake store, injected environment): each key state in the list and the field; Replace and "Keep the stored key"; Delete falling back to the variable; Save order (file, key, swap) and a failed key write swapping nothing; Anthropic refused without a key; the cloud line per Provider; a stored key never shown beyond its last four characters.
- Hand check by the human: a key saved on Windows, the app restarted, Claude answers.
- `CLAUDE.md` "Done" holds.

## Answer

Built by AFK (2026-12-16).

- **`SettingsViewModel`** now takes the `CredentialStore` and the environment lookup (`Function<String, @Nullable String>`); `App` keeps both and builds `Models` from the same pair, so the screen and the Model read one store. `App`'s package-private constructor takes the store and the lookup in place of a `Models`.
- **Key states.** The ViewModel keeps only the last four characters of each stored key (read when the screen opens, after a Save and after Delete); the full key never enters it. A blank stored key counts as none, as in `Models`. The list's key line: "Key stored (…ab12)", "Key from the environment", "No key yet" (Anthropic), "No key (optional)" (OpenAI-compatible), "No key needed" (Ollama).
- **The key field** (Anthropic and OpenAI-compatible): the stored row with Replace and Delete; Replace shows the password field and "Keep the stored key"; Delete calls `CredentialStore.delete` at once and the field falls back to the variable or no key; the variable and no-key prompts and captions of [Settings screen](11-settings-screen.md); with no credential store the field is disabled with the no-store line, or the variable line when it is set. A typed key counts as a change for the leave question and is cleared by a Provider switch, by "Keep the stored key", and by a Save.
- **Save.** Anthropic with no stored key, no variable and no typed key is refused ("Enter an API key, or set FLASHCARDS_ANTHROPIC_API_KEY."). Otherwise: the `model.*` lines, then the typed key (stripped) to the store, then the swap. A failed store write shows "The key was not stored: <cause>. The Model in use did not change." and swaps nothing; the file is already written, and a second Save writes it again. A failed Delete shows "The key was not deleted: <cause>."
- **The cloud line** under the fields: Anthropic "… sent to Anthropic.", OpenAI-compatible "… sent to the server at this address.".
- **View**: `SettingsView` adds the key field (stored row, `PasswordField`, "Keep the stored key") and the cloud line; style classes `settings-stored-key-row` and `settings-stored-key`.
- **Tests**: `SettingsViewModelTest` covers each key state in the list and the field, the cloud line, no credential store, the Anthropic refusal, the Save order and a failed key write, Replace and "Keep the stored key", and Delete falling back to the variable. It uses its own recording `CredentialStore` (it must fail and log order with the file write), so `viewmodel` still does not depend on `core`'s test-jar.
- **Not done here**: the hand check (a key saved on Windows, the app restarted, Claude answers) is the human's.

Next: Deleting the key of the Provider in use does not rebuild the running Model, which keeps the deleted key until the next Save or start; the human may want Delete to swap like Save does. Replace does not focus the password field, for the same reason as "Keep editing" in [Settings: reach it and Save](22-settings-reach-it-and-save.md) (Views may not `subscribe`). The Model list's "Enter the API key to list the Models." belongs to [Settings: Model list and Test connection](24-settings-model-list-and-test-connection.md), which should read the key state from `SettingsViewModel`'s `keyState`. Ticket 24 goes better in a fresh session: "Work `.scratch/ai-backend/issues/24-settings-model-list-and-test-connection.md` with `/afk-ticket`; `SettingsViewModel` from tickets 22 and 23 is the base."
