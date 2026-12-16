Type: task
Status: resolved
Session: 3c5569be-3def-4bbb-b06e-00e06b581fd1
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

## Answer

Built by AFK (2026-12-16).

- **Port.** `ModelCatalog` in `core.model` (`List<String> models() throws ModelException`); "Model list" in `GLOSSARY.md`.
- **`model` module.** `Models.catalog(ModelConfig, @Nullable String typedKey)`: a typed, not yet stored key wins over the stored key and the environment, so the list and Test connection work before Save. Ollama and OpenAI-compatible go through `OpenAiModelCatalog` (`/v1/models`, connect and read timeouts from `model.timeout`), Anthropic through `AnthropicModelCatalog`; `NONE` and `MOCK` list nothing; Anthropic with no key fails with a plain `ModelException`. `ProviderModel.catalog(...)` wraps the LangChain4j catalog and maps failures with the same `failure(...)`, so `ProviderModel.java` stays the only file that catches `RuntimeException`. The catalogs have no retry option and send one request.
- **401 on a catalog.** A catalog throws LangChain4j's raw `HttpException`, not `AuthenticationException` as the chat models do, so `reasonOf` now maps a 401 or 403 `HttpException` to `KEY_REJECTED` (row in `docs/workflow.md`).
- **Cause text.** The translation of a `ModelException` (reason with its connection, otherwise the detail) moved from `AiPanelViewModel` to `ShellViewModel.cause`, now used by both. `ShellViewModel.count` takes extra arguments after the count.
- **`SettingsViewModel`** takes a `BiFunction<ModelConfig, @Nullable String, ModelCatalog>`, the `UiThread` and a background `Executor`; `App` passes `models::catalog` and its own pair. The list is asked for when the screen opens, on a Provider switch, on `addressEntered()` (Enter or leaving the address), on `keyLeft()` with a typed key, and on `reloadModels()`; each request has a number and only the newest one lands. The caption: "Loading the Models…", "2 Models on Ollama" / "3 Modele w Ollama" (plural forms), "<translated cause> Type the Model's name by hand.", "Enter the API key to list the Models." (Anthropic with no typed, stored or environment key, from `keyState`), "Enter the address to list the server's Models.".
- **Test connection** (`Ctrl+T`, in the overlay, disabled and a no-op for Off) uses the same catalog: "Testing…", "Connected to Ollama: qwen3.5:9b is there.", "Connected to Ollama: 2 Models." for a blank name, "Ollama has no Model named llama3." (built as a `NO_SUCH_MODEL` `ModelException`, so the text is the AI panel's), or the translated cause; the precondition lines above when the key or the address is missing. A newer test drops an older reply; opening the screen or switching the Provider clears the line.
- **View.** The Model field is an editable `ComboBox` (editor text bound to the name) with a reload icon button and its tooltip; the caption row has a 16 px spinner and a warning icon. The footer has the Test connection button (`NETWORK_CHECK`, `Ctrl+T` badge) at the left, and the test line above it (spinner, `CHECK_CIRCLE_OUTLINE` success, `ERROR_OUTLINE` danger). Views may not `subscribe`, so two small bound helpers follow the existing idiom: `FieldLeft` (runs an action when a field loses focus) and `ComboItems` (sets the combo's items and keeps the typed text).
- **Tests.** `ProviderModelTest`: both catalogs list names on the fake server (the typed key is sent as `x-api-key`), a 401 and a refused connection map to their reasons. `SettingsViewModelTest`: each caption state, a stale reply dropped, each Test connection result, each fetch trigger.
- **Not done here**: the hand check (Ollama's list; Test connection with Ollama stopped) is the human's.

Next: `ComboItems` restores the typed text after `setAll`, since an editable `ComboBox` may clear its value when its items change; the hand check should confirm the name survives a reload and that picking from the list fills the field. Test connection does not refresh the Model list with the names it got; it could, at no cost. The list is not asked for again when the timeout changes. This was the last Settings ticket; the next unblocked work is [Anthropic tuning](25-anthropic-tuning.md) once [Prompts against Claude](12-prompts-against-claude.md) is resolved, which goes better in a fresh session.
