Type: task
Status: resolved
Session: 22513c11-53ed-46c0-a916-3b987e7540f0
Blocked by: 18

# Anthropic and its API key

## Question

The Anthropic Provider and key lookup without a native store, from [Where the key lives](07-where-the-key-lives.md) and [Library and adapter shape](05-library-and-adapter-shape.md):

- `CredentialStore` in `core.model`: `available()`, `read(Provider)`, `save(Provider, String)`, `delete(Provider)`; an in-memory fake in `core`'s test-jar. Until [Windows Credential Manager adapter](20-windows-credential-manager-adapter.md), `App` passes a store that is not `available()`.
- `Models` becomes an instance holding the store and the environment lookup (`Function<String, String>`, `App` passes `System::getenv`); `App` passes `models::of` where `Models::of` went. The key is looked up when the Model is built: a stored key wins, else `FLASHCARDS_<PROVIDER>_API_KEY` derived from the constant.
- `anthropic` builds `AnthropicChatModel` through the same `ProviderModel` (same limits as the other Providers; tuning is [Anthropic tuning](25-anthropic-tuning.md)'s). `openai-compatible` passes a key when there is one, `null` otherwise.
- Anthropic with no key is a configuration problem at start: Home's toast "No key for Anthropic: save one in Settings or set FLASHCARDS_ANTHROPIC_API_KEY" (both languages), and `Model.none()`, before `AnthropicChatModel.build()` can throw.

## Done when

- `model` tests: a stored key wins over the variable; the variable alone is used; the Anthropic request on the fake server carries the key and `max_tokens`; OpenAI-compatible with no key sends no `Authorization`.
- A start with `anthropic` and no key shows the toast (test with the fake store and an empty environment). No test reads the real store or environment.
- Hand check by the human, once a key exists ([Prompts against Claude](12-prompts-against-claude.md)): a normal Session against Claude.
- `CLAUDE.md` "Done" holds.

## Answer

Built by AFK (2026-12-16).

- **`CredentialStore`** (`core.model`): `available()`, `read(Provider)` (an `Optional`), `save(Provider, String)` and `delete(Provider)`, the last two throwing `IOException` when the store does not take the change. `CredentialStore.none()` is the store of a system that keeps no key: not available, reads nothing, refuses to save or delete. `App` passes it until [Windows Credential Manager adapter](20-windows-credential-manager-adapter.md). `FakeCredentialStore` in `core`'s test-jar is an available store in memory; `ui` now has `core`'s test-jar as a test dependency.
- **`Provider.keyVariable()`** derives `FLASHCARDS_<CONSTANT>_API_KEY` (`FLASHCARDS_ANTHROPIC_API_KEY`, `FLASHCARDS_OPENAI_COMPATIBLE_API_KEY`); Settings can name the variable through it.
- **`Models`** is an instance, `new Models(CredentialStore, Function<String, @Nullable String>)`; `App` builds it with `CredentialStore.none()` and `System::getenv` and takes it in its package-private constructor, so `AppTest` passes the fake store and an empty environment. `models.of(config)` looks the key up when it builds the Model: a non-blank stored key wins, else the variable, a blank value counting as none. `of` throws the new checked `MissingKeyException` (`core.model`, carries the `Provider`) for Anthropic with no key, before `AnthropicChatModel.build()` runs; a caller that wants a `Function<ModelConfig, Model>` has to handle it.
- **Anthropic** builds `AnthropicChatModel` in `ChatModels` (address, key, Model name, `model.timeout`, `maxRetries(0)`) under the same `ProviderModel`, so the per-request limits reach `max_tokens` and failures map as for the other Providers. OpenAI-compatible passes its key, or `null`, which sends no `Authorization` header.
- **Home's toast**: `HomeViewModel.warnMissingKey(Provider)` puts "No key for Anthropic: save one in Settings or set FLASHCARDS_ANTHROPIC_API_KEY" / "Brak klucza dla Anthropic: zapisz go w Ustawieniach albo ustaw FLASHCARDS_ANTHROPIC_API_KEY" (`home.modelConfig.noKey`) on the toast's problem line, re-rendered when the language changes; the title and text stay those of a broken configuration. The Provider's display name moved from `AiPanelViewModel` to `ShellViewModel.providerName`, which both use.
- **Tests**: `ProviderModelTest` records the key headers on the fake server: a stored key wins over the variable, the variable alone is used, the Anthropic request carries `x-api-key` and `max_tokens`, OpenAI-compatible sends `Authorization: Bearer` only with a key. `ModelsTest`: Anthropic with no key throws `MissingKeyException`. `AppTest`: a start with `anthropic` and no key shows the toast. No test reads the real store or environment.
- **Glossary**: **Credential store**.
- **Not done here**: the hand check of a normal Session against Claude waits for a key ([Prompts against Claude](12-prompts-against-claude.md)).

Next: The toast's text line still says "AI actions are off until config.properties is fixed and the app restarted", which is half right for a missing key (setting the variable and restarting fixes it, `config.properties` needs no change); the human may want a second text for this case once Settings can store a key. `CredentialStore.save` and `delete` throw `IOException`; [Windows Credential Manager adapter](20-windows-credential-manager-adapter.md) may keep that or wrap the Windows error code in it. Settings (tickets 22-23) will need `Models` to tell whether a Provider has a key and where it comes from (stored or variable) without building a Model; `Models.key` is private now and is the place to widen.
