Type: task
Status: ready-for-agent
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
