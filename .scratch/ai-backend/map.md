# AI backend

## Destination

Every architectural decision for the real Model backend is made: the library, the `model` module and its fence, the Model connection configuration (properties file and a Settings screen), where API keys live, failures, timeouts and cancel, and the prompts per AI action. ADRs exist where a decision is hard to reverse. The way is written down as `ready-for-agent` implementation tickets in this effort, so `/afk` can build normal Sessions that talk to Ollama, Anthropic or any OpenAI-compatible server for Ask, Translate, Mnemonic and Condense. This map plans; it builds nothing.

## Notes

- **Input.** [Backend handoff](../ai-ui-skeleton/backend-handoff.md) holds everything the UI skeleton settled: the `Model` port in `core.model` (blocking, one method per AI action, `ModelException`), threading on virtual threads, Cancel, the `ModelConfig` keys and ADR `docs/adr/0001-config-binding.md`. Read it before any ticket.
- **Ticket types.** `Type:` is `research` (AFK, resolved by a subagent with the `research` skill, findings on a local `research/<name>` branch, never merged; agents do not push), `grilling` (HITL: `grilling` and `domain-modeling` skills), `prototype` (HITL: `prototype` skill), `task` (HITL here). `Status:` is `ready-for-human`, `ready-for-agent`, `claimed` or `resolved`. A ticket is unblocked when every ticket in its `Blocked by:` is `resolved`. Ticket `04` should also consult the `codebase-design` skill.
- **Planning only.** Implementation is written as `ready-for-agent` tickets once the decisions behind it are closed, and run by `/afk` outside this map. A new dependency is chosen in a HITL ticket.
- **Settled while charting (2026-12-13).**
  - Providers: Ollama (local), Anthropic, and a generic OpenAI-compatible one. Ollama is its own Provider in the configuration and on the Settings screen, with its own defaults and its list of installed models, whether or not it shares an adapter with OpenAI-compatible. Adding a Provider stays one constant and one adapter.
  - One active Model for every AI action at a time.
  - The library is chosen from research, Spring AI included, against: no Spring container, dependency weight and convergence, interrupt on virtual threads, timeouts, structured output, streaming later, release cadence.
  - Adapters live in a new Maven module `model`; the `Model` port stays in `core`; only `ui` (the composition root `App`) reaches `model`, `viewmodel` never does.
  - Configuration stays flat: `model.provider` (`none` | `mock` | `ollama` | `anthropic` | `openai-compatible`), `model.endpoint` (blank means the Provider's default; required for OpenAI-compatible), `model.name`, and a new `model.timeout` (about 120 s by default; local Models on a CPU are slow). Switching the Provider on the Settings screen resets the address and the Model name to the new Provider's defaults. No per-Provider sections.
  - API keys are never in `config.properties`: the OS credential store, one key per Provider so a switch keeps them, with an environment variable as a fallback.
  - A Settings screen for the Model connection writes `config.properties` and swaps the active Model without a restart; a hand edit of the file still works and is read at the next start. The file is not watched.
  - Settings lists the Provider's Models (`/v1/models` on every Provider, Ollama included, since [Library and adapter shape](issues/05-library-and-adapter-shape.md)) and has "Test connection". `connected()` means configured, not reachable: an unreachable Provider shows the usual error with Retry on the first AI action. No check at start.
  - Cancel interrupts the HTTP call: `Future.cancel(true)`, allowed through a Checkstyle exemption for the `Interruption` key (the human's edit), since [Failures, timeouts and cancel](issues/08-failures-timeouts-and-cancel.md).
  - One fixed reply length limit per AI action, in code. No cost tracking.
  - Prompts are templates in the `model` module's resources, a system and a user template per AI action, shared by every Provider; the user does not edit them. A reply is in the language of the Card's answer, except a Translation and a Follow-up (the language of its question, since [Prompts per AI action](issues/10-prompts-per-ai-action.md)).
  - Tests: adapters run against a fake HTTP server on the JDK's `com.sun.net.httpserver` with recorded replies, so `verify` stays offline; a manual smoke test against a live Ollama and Claude stays out of `verify`.
  - A cloud Provider (Anthropic, OpenAI-compatible) gets one line on the Settings screen saying the Card's text leaves the machine; no separate consent.
  - Voice answer: with a real Provider, `5` or its button shows a toast saying the feature is not implemented yet. The Demo session (and `mock`) keep the simulated flow.
- **Product language.** `GLOSSARY.md` has **Provider** and **Model connection** (2026-12-13), **API key** and **Settings** (2026-12-16).

## Decisions so far

<!-- the index: one line per closed ticket, enough to judge relevance, then zoom the link for the detail the ticket holds -->

- [AI library for Java](issues/01-ai-library-for-java.md): recommends no AI library (JDK `HttpClient` + Jackson 2.x, two adapters); LangChain4j runner-up; Spring AI and the official SDKs too heavy (120-140 MB, 10-17 convergence pins).
- [Provider APIs](issues/02-provider-apis.md): one OpenAI-compatible adapter serves Ollama (losing only `num_ctx` per request); Anthropic keeps its own Messages API; per-Provider quirks for tokens, errors and retries.
- [OS credential store from Java](issues/03-os-credential-store.md): known libraries unmaintained, alternatives young; recommends our own FFM adapter, Windows first, environment variable fallback; needs `--enable-native-access`.
- [Library and adapter shape](issues/05-library-and-adapter-shape.md): LangChain4j 1.25 (`-open-ai`, `-anthropic`, low-level `ChatModel`) over our own HTTP code; one `Model` implementation over a per-Provider `ChatModel` factory, Ollama through `OpenAiChatModel`; it alone may catch `RuntimeException`; ADR 0002.
- [Model module and its fence](issues/04-model-module-and-fence.md): module `model`, one package `dev.projectf.model`, `Models.of(ModelConfig)` moves there, only `App` reaches it, ViewModels get a `Function<ModelConfig, Model>`; `AiPanelViewModel` swaps its session Model and running requests finish on the old one; ADR 0003.
- [Model connection configuration](issues/06-model-connection-configuration.md): `openai-compatible` binds to `OPENAI_COMPATIBLE`; default addresses on `Provider` in `core`, no default Model name; a blank name (or OpenAI-compatible address) is a configuration problem; `model.timeout=120s`; Settings rewrites the `model.*` lines in place and atomically through the binder's inverse, then swaps the Model; a failed write swaps nothing; ADR 0001 amended.
- [Where the key lives](issues/07-where-the-key-lives.md): Windows Credential Manager through our own FFM adapter behind `CredentialStore` in `core.model` (over `secret-store`); entry `Flashcards/<provider>`; app-specific `FLASHCARDS_<PROVIDER>_API_KEY` as the fallback, a stored key wins; looked up when the Model is built; a missing Anthropic key is a configuration problem; no file fallback.
- [Failures, timeouts and cancel](issues/08-failures-timeouts-and-cancel.md): the line says which AI action failed, the cause on a new line; four causes translated (not reachable, key rejected, no such Model, timeout) through an optional reason on `ModelException`, the real cause otherwise; Settings maps alike; `maxRetries(0)`; a cut reply ends in `…`; `model.timeout` bounds the wait for headers; `cancel(true)` stops the call in 2 ms (spike) through a Checkstyle exemption for `Interruption`.
- [Live Models to try against](issues/09-live-models-to-try-against.md): `qwen3.5:9b` on Ollama 0.40.22 (RTX 5070 Ti, 16 GB); Ollama's `/v1` stands in for OpenAI-compatible; thinking is on by default over `/v1` and `reasoning_effort: "none"` turns it off; no Anthropic key yet, Claude moves to [Prompts against Claude](issues/12-prompts-against-claude.md).
- [Prompts per AI action](issues/10-prompts-per-ai-action.md): two `PromptTemplate` files per AI action in [assets/prompts](assets/prompts/); the Card in tags, Deck and Category kept; Follow-ups as chat turns, replying in the question's language; no LaTeX; limits 512 / 256 / 1,024 / 4,096 tokens (Condense, Mnemonic, Follow-up, Translate); Ollama always sends `reasoning_effort: "none"`; `qwen3.5:9b` is weak at Polish, `gemma4` 26B much better.
- [Settings screen](issues/11-settings-screen.md): layout "Providers and details" (Provider list with key states, details beside it); reached from Home `4`, a top-bar gear, `Ctrl+,`, Home's toast and the disconnected AI panel; Save stays with a green line; leaving with changes asks; Test connection lists the Models, no tokens; `mock` not listed.
- [Implementation tickets](issues/13-implementation-tickets.md): twelve tickets: the human's [Prepare the model module](issues/14-prepare-the-model-module.md) (every guarded edit and dependency), then AFK from the fence through the configuration, Ollama and OpenAI-compatible replies, failures and Cancel, Anthropic and the key, the Windows adapter, the configuration write and three vertical Settings tickets; only [Anthropic tuning](issues/25-anthropic-tuning.md) waits on Prompts against Claude; `ProviderModel` is the boundary class; Settings lists Models through a new `ModelCatalog` port.
- [Prepare the model module](issues/14-prepare-the-model-module.md): empty `model` module on LangChain4j 1.25.0 (`-open-ai`, `-anthropic` via the BOM); `slf4j-api` pinned to 2.0.20 for convergence with ArchUnit, `slf4j-nop` 2.0.20 at runtime in `ui`; Checkstyle allows `@SuppressWarnings("Interruption")` and `IllegalCatch` in `ProviderModel.java` only.
- [Move the Model factory into the model module](issues/15-model-module-fence.md): `Models.of` in `dev.projectf.model` replaces `Model.of`, `App` calls it, `ModelsTest` moved there; `UiRulesTest` keeps Views off `model`; `FenceRulesTest` keeps `dev.langchain4j..` inside `dev.projectf.model`.
- [New Providers in the configuration](issues/16-new-providers-in-the-configuration.md): `OLLAMA`, `ANTHROPIC`, `OPENAI_COMPATIBLE` with `defaultEndpoint()`; enums read `-`/`_` alike in any case; `Duration` as `120s`, `model.timeout=120s`; `ModelConfig.check()` refuses a blank name or OpenAI-compatible address, its messages name no Provider (fence); `App` checks at start; `Models.of` gives `Model.none()` for the three.
- [Ollama and OpenAI-compatible replies](issues/17-ollama-and-openai-compatible-replies.md): `ProviderModel` over `OpenAiChatModel` from `ChatModels` (`maxRetries(0)`, no key, Ollama `reasoningEffort("none")`); prompts copied into `model`'s resources; `maxOutputTokens` maps to `max_tokens`; a LENGTH reply ends in `…`; LangChain4j errors become `ModelException`; `Model.evaluatesVoiceAnswers()` drives the AI panel's "not implemented yet" toast.
- [Failures and Cancel](issues/18-failures-and-cancel.md): `ModelException` carries an optional `Reason` (four values) with the `ModelConfig` it failed on and a one-line detail cut at 200 characters; `ProviderModel` maps an interrupt (no reason, flag kept), then the cause chain; the AI panel shows "<action> failed." and the cause on a second line, the detail in a tooltip only with a reason; Cancel is `Future.cancel(true)`; `model.timeout` bounds the wait for headers.
- [Anthropic and its API key](issues/19-anthropic-and-its-api-key.md): `CredentialStore` port in `core.model` (`none()` until the Windows adapter, `FakeCredentialStore` in the test-jar); `Models` is an instance over the store and `System::getenv`, a stored key wins over `FLASHCARDS_<PROVIDER>_API_KEY` (`Provider.keyVariable()`); `AnthropicChatModel` under `ProviderModel`; Anthropic with no key throws `MissingKeyException` and shows Home's toast in both languages.
- [Windows Credential Manager adapter](issues/20-windows-credential-manager-adapter.md): `WindowsCredentialStore` in `ui` over `Advapi32` through FFM, `Flashcards/<provider>` generic credentials as UTF-16LE; `forSystem(os.name)` falls back to `CredentialStore.none()`; `@SuppressWarnings("restricted")` allowed for this file only in `config/checkstyle.xml`; `--enable-native-access=javafx.graphics,ALL-UNNAMED`.

## Not yet specified

- Streaming replies token by token: what it costs in the chosen library and whether the port and the AI panel should take it.
- Whether Home or the AI panel shows which Provider and Model are active (Settings shows it, since [Settings screen](issues/11-settings-screen.md)).
- Whether a long Condensed answer, Translation or the AI panel needs a size limit once real replies are longer than the mock's (carried over from [AI UI skeleton](../ai-ui-skeleton/map.md)).
- Diagnostics: whether failed calls are logged anywhere the user or a developer can read.

## Out of scope

- A real Voice answer: microphone capture, speech-to-text, and what a `Recording` carries. A separate effort; here only the "not implemented yet" toast.
- A different Model per AI action.
- Cost or token tracking and spend limits.
- Prompts the user can edit.
- Watching `config.properties` for changes while the app runs.
- Writing AI results to disk, or any cache across app runs.
- Storing an API key in the macOS Keychain or Linux Secret Service: those systems use the environment variable for now ([Where the key lives](issues/07-where-the-key-lives.md)). A native adapter there is a later effort behind the same port.
