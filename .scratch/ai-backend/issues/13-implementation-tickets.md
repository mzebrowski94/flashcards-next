Type: grilling
Status: resolved
Blocked by:

# Implementation tickets

## Question

How does the build slice into `ready-for-agent` implementation tickets in this effort, so `/afk` can work through them in order? Every decision behind them is closed in the map's Decisions so far, except the Anthropic tuning that waits on [Prompts against Claude](12-prompts-against-claude.md). Settle:

- The slices and their order, each one session big and each leaving `verify` green: for example the `model` module and its fence, the binder's `Duration` branch, the hyphenated enum spelling and `Provider` defaults, the `ModelConfig` check, the configuration write (`ConfigBinder.properties` and the line-by-line atomic write), `CredentialStore` and the Windows FFM adapter, the LangChain4j `Model` with the prompt templates and the failure mapping, `cancel(true)`, the Settings screen from [Settings screen](11-settings-screen.md) (and whether its ViewModel and View are one slice or two), the Model swap without a restart, the Voice answer toast.
- Which slices AFK cannot do alone and what the human does first: creating the `model` module edits the root `pom.xml` and `CLAUDE.md`; the `Interruption` exemption goes in `config/checkstyle.xml`; a new dependency (LangChain4j) is the human's.
- Which slice waits on [Prompts against Claude](12-prompts-against-claude.md) (the Anthropic reply limits, a template change if any), so the rest need not.
- What each ticket's acceptance names: the behaviour a View can see, the ADRs it amends, its `Config-Key:` trailers.

## Answer

Grilled with the human (2026-12-16); every recommendation accepted. Twelve tickets, `14` to `25`:

| # | Ticket | Status | Blocked by |
|---|---|---|---|
| 14 | [Prepare the model module](14-prepare-the-model-module.md) | `ready-for-human` (task, with an agent online) | |
| 15 | [Move the Model factory into the model module](15-model-module-fence.md) | `ready-for-agent` | 14 |
| 16 | [New Providers in the configuration](16-new-providers-in-the-configuration.md) | `ready-for-agent` | 15 |
| 17 | [Ollama and OpenAI-compatible replies](17-ollama-and-openai-compatible-replies.md) | `ready-for-agent` | 16 |
| 18 | [Failures and Cancel](18-failures-and-cancel.md) | `ready-for-agent` | 17 |
| 19 | [Anthropic and its API key](19-anthropic-and-its-api-key.md) | `ready-for-agent` | 18 |
| 20 | [Windows Credential Manager adapter](20-windows-credential-manager-adapter.md) | `ready-for-agent` | 19 |
| 21 | [Writing the configuration](21-writing-the-configuration.md) | `ready-for-agent` | 16 |
| 22 | [Settings: reach it and Save](22-settings-reach-it-and-save.md) | `ready-for-agent` | 19, 21 |
| 23 | [Settings: the API key](23-settings-the-api-key.md) | `ready-for-agent` | 20, 22 |
| 24 | [Settings: Model list and Test connection](24-settings-model-list-and-test-connection.md) | `ready-for-agent` | 23 |
| 25 | [Anthropic tuning](25-anthropic-tuning.md) | `ready-for-agent` | 12, 19 |

- **The human first.** One task, [Prepare the model module](14-prepare-the-model-module.md), holds every guarded edit and every new dependency: the root `pom.xml` (module, `langchain4j-bom`, `slf4j-nop` version), `model/pom.xml` with an empty package (a `<module>` line without its pom breaks the build), `CLAUDE.md` "Modules", and `config/checkstyle.xml` (the `Interruption` exemption, `IllegalCatch` suppressed for `ProviderModel.java` only). Moving `Models.of` and the ArchUnit rules are AFK's. Over one guarded edit inside each AFK ticket, which would block it.
- **The boundary class** is `ProviderModel`: it implements `Model` and, from [Settings: Model list and Test connection](24-settings-model-list-and-test-connection.md), the catalog, so it stays the only class that catches `RuntimeException`. Named now because the Checkstyle suppression names its file.
- **Listing Models from Settings** goes through a new port `ModelCatalog` in `core.model` and a `Function<ModelConfig, ModelCatalog>` beside the `Function<ModelConfig, Model>`. Over a `models()` method on the `Model` port (the AI panel never lists) and one combined connection type. It is a code name, not a domain word: no glossary entry.
- **Order.** Configuration before adapters: until an adapter exists, `Models.of` returns `Model.none()` for its Provider. Failures and Cancel come after the first real replies; the Windows adapter after the store port; the configuration write before the screen. The `Blocked by:` lines follow real dependencies, so numeric order is a valid run order.
- **Settings** is three vertical tickets (ViewModel and View each): reach it and Save, the API key, the Model list and Test connection. Over a ViewModel ticket and a View ticket: each slice ends in something to click through, and its ViewModel tests check what its View shows.
- **Only [Anthropic tuning](25-anthropic-tuning.md) waits on [Prompts against Claude](12-prompts-against-claude.md).** Anthropic ships in [Anthropic and its API key](19-anthropic-and-its-api-key.md) with the other Providers' limits; the tuning ticket may end with no diff.
- **Acceptance.** Each ticket links the deciding tickets instead of restating them, and its "Done when" names ViewModel tests by what a View shows, the ADR it amends (0001 in 16 and 21), its `Config-Key:` and `Decision:` trailers where settled (16), and a hand check for the human where a View or a live Provider changes. The [backend handoff](../../ai-ui-skeleton/backend-handoff.md) is not updated: these tickets supersede it.
