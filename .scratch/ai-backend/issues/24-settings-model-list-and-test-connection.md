Type: task
Status: ready-for-agent
Blocked by: 23

# Settings: Model list and Test connection

## Question

The list and the test of [Settings screen](11-settings-screen.md), spending no tokens:

- A port `ModelCatalog` in `core.model` (`List<String> models() throws ModelException`); the Settings ViewModel takes a `Function<ModelConfig, ModelCatalog>` and `App` passes `models::catalog`. `ProviderModel` serves it through `OpenAiModelCatalog` (`/v1/models`, Ollama included) and `AnthropicModelCatalog`, with `maxRetries(0)` and the failure mapping of [Failures and Cancel](18-failures-and-cancel.md), so it stays the only class that catches `RuntimeException`.
- The Model field becomes the editable combo with the reload button; its caption shows loading, the count (Polish plural forms), a failure with "Type the Model's name by hand.", or what is missing before it can ask. It fetches when the screen opens, on a Provider switch, on `Enter` in or leaving the address, on leaving the key field with a typed key, and on reload; a reply to an older request is dropped.
- "Test connection" (`Ctrl+T`, in the overlay; disabled for Off): the spinner, "Connected to <Provider>: <name> is there." or "… 3 Models.", a missing name ("<Provider> has no Model named <name>.") or the translated cause.

## Done when

- `model` tests on the fake server: both catalogs list names; a 401 and a refused connection map to their reasons.
- ViewModel tests: each caption state; a stale reply dropped; each Test connection result; the fetch triggers.
- Hand check by the human: Ollama's list, and Test connection with Ollama stopped.
- `CLAUDE.md` "Done" holds.
