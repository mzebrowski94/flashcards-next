# Provider adapters live in their own module, `model`, which only the composition root reaches

The real Model backend speaks HTTP and JSON to Ollama, Anthropic and OpenAI-compatible servers and tests against a fake HTTP server. It goes into a new Maven module `model` that depends on `core` and LangChain4j (ADR 0002) only: not into `core`, which stays plain domain logic with no wire formats or third-party dependencies, and not into `ui`, where Views and the UI-thread adapter could reach HTTP code. The `Model` port, `ModelConfig` with its `Provider` enum and default file, `Model.none()` and `Model.mock()` stay in `core`, because `viewmodel`, its tests and the Demo session use them.

## The mechanism

- One package, `dev.projectf.model`. The adapters are package-private; the one public class is `Models`, whose `static Model of(ModelConfig)` holds the exhaustive switch over `Provider` that `Model.of` held in `core`. `NONE` and `MOCK` return `Model.none()` and `Model.mock()`. Adding a Provider is a constant in `ModelConfig.Provider`, a case in `Models.of` and its LangChain4j `ChatModel` in `model`.
- Only `App` reaches `dev.projectf.model`: `UiRulesTest`'s rule that only the composition root reaches `core` covers `model` too. `viewmodel` has no Maven dependency on `model`, as it has none on `ui`; its pom is the fence, with no ArchUnit rule of its own. `FenceRulesTest` covers the new package like every other once `architecture` has `model` as a test dependency. No LangChain4j type leaves `dev.projectf.model`, and only the port implementation calls LangChain4j (ADR 0002).
- A ViewModel that needs a new Model, such as the Settings screen's, takes a `java.util.function.Function<ModelConfig, Model>`, which `App` fills with `Models::of`. When the key store arrives, `Models` gets an instance with the store in its constructor, and the `Function` stays.

## Considered options

- Adapters in `core`: rejected. `core` would carry the HTTP and JSON code and its dependency into `viewmodel` and every test there.
- A package per Provider: rejected. The fence rule lets only interfaces, records, enums and exceptions cross packages, so each adapter would have to turn public or get an interface with one implementation.
- A port type in `core` for building a Model: rejected until it needs a second method. `Function` says enough.

## Consequences

- `Model.of` leaves `core`; the tests that call it (`ModelConfigTest`) move to `model`.
- The root `pom.xml` and the "Modules" list in `CLAUDE.md` get a `model` entry. AFK sessions cannot write either path, so the step that creates the module needs the human.
