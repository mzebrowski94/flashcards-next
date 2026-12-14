Type: grilling
Status: resolved

# Model module and its fence

## Question

The shape of the new Maven module `model` that holds the Provider adapters, with the `Model` port staying in `core`:

- Its name and packages, and what it depends on (`core` only, plus the library of [Library and adapter shape](05-library-and-adapter-shape.md)).
- Where `Model.of(ModelConfig)` goes: today a static factory on the port in `core`, which cannot reach adapters in a module that depends on `core`. `none()` and `mock()` may stay in `core`.
- The ArchUnit rules in `architecture`: only `ui` (the composition root `App`) reaches `model`; `viewmodel` never does; `FenceRulesTest` for the new packages; per [Library and adapter shape](05-library-and-adapter-shape.md), no LangChain4j type leaves `model`, and only the port implementation calls LangChain4j.
- How the active Model is swapped at run time when the Settings screen saves: `AiPanelViewModel` takes its normal Sessions' Model in the constructor today. A holder in `core` or `viewmodel`? What happens to requests already running on the old Model?

Consult the `codebase-design` skill. Likely an ADR: a new module is hard to reverse.

## Answer

Grilled with the human (2026-12-14); all seven recommendations accepted. Recorded in ADR [docs/adr/0003-model-adapters-in-their-own-module.md](../../../docs/adr/0003-model-adapters-in-their-own-module.md).

- **Name and packages.** Maven module `model` (artifactId `model`), one package `dev.projectf.model`: package-private adapters, one public class. A package per Provider would force public adapters or one-implementation interfaces past the fence rule.
- **Dependencies.** `core` (main, plus its test-jar for tests) and LangChain4j's `-open-ai` and `-anthropic` modules, per [Library and adapter shape](05-library-and-adapter-shape.md); nothing else, no JavaFX, no `viewmodel`. Tests use the JDK's `com.sun.net.httpserver`.
- **`Model.of`.** It leaves the port. `public final class Models` in `model` has `static Model of(ModelConfig)` with the exhaustive switch over `Provider`; `NONE` and `MOCK` return `Model.none()` and `Model.mock()`. `Model.none()`, `Model.mock()`, `ModelConfig`, `Provider` and the default file stay in `core`. Adding a Provider is a constant in `core`, a case in `Models.of` and an adapter in `model`.
- **Building a Model from `viewmodel`.** The Settings screen's ViewModel takes a `java.util.function.Function<ModelConfig, Model>`; `App` passes `Models::of`. No new port type. When the key store arrives, `Models` becomes an instance holding it, and the `Function` stays.
- **Run-time swap.** No holder type and no switching decorator (its `connected()` would change with no binding notified). `AiPanelViewModel` gets one method that replaces its session Model. Outside the Demo session it also sets the `model` property, so the connected state, the panel and the buttons refresh through the existing bindings. Running requests keep the Model they were asked on (`askedModel`, already captured per request), finish there and land on their Card. Replies already kept on Cards stay for the app run. The old Model is not closed: the port has no lifecycle.
- **ArchUnit.** `UiRulesTest`'s "only the composition root reaches `core`" rule widens to `dev.projectf.model..`. No ArchUnit rule for `viewmodel` to `model`: the `viewmodel` pom is the fence, as it is for `viewmodel` to `ui`. `FenceRulesTest` needs no new rule; `architecture` gets `model` as a test dependency. [Library and adapter shape](05-library-and-adapter-shape.md) settled it: LangChain4j types stay inside `dev.projectf.model`, and only the port implementation calls LangChain4j.
- **ADR.** `0003` covers the module, its single package, the factory's move and the fence; the run-time swap stays out of it, being cheap to reverse.

Next: the step that creates the module edits the root `pom.xml` and `CLAUDE.md` "Modules", paths an AFK session cannot write, so it is either a HITL task or the human applies those two edits before an AFK ticket runs.
