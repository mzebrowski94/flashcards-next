Type: task
Status: resolved
Blocked by: 14

# Move the Model factory into the model module

## Question

Put the fence of [Model module and its fence](04-model-module-and-fence.md) ([ADR 0003](../../../docs/adr/0003-model-adapters-in-their-own-module.md)) in place in the module [Prepare the model module](14-prepare-the-model-module.md) created:

- `Model.of(ModelConfig)` leaves the port: `public final class Models` in `dev.projectf.model` has `static Model of(ModelConfig)` with the exhaustive switch over `Provider`; `NONE` and `MOCK` return `Model.none()` and `Model.mock()`. `App` calls it. `Model.none()`, `Model.mock()`, `ModelConfig`, `Provider` and the default file stay in `core`.
- `UiRulesTest`'s "only the composition root reaches `core`" rule widens to `dev.projectf.model..`.
- An ArchUnit rule: no class outside `dev.projectf.model` depends on `dev.langchain4j..`.

## Done when

- The app behaves as before; the tests that called `Model.of` call `Models.of` (a `model` test for `NONE` and `MOCK`).
- The ArchUnit rules fail on a deliberate breach (checked once, not kept).
- `CLAUDE.md` "Done" holds.

## Answer

The fence is in place; the app behaves as before.

- `public final class Models` in `dev.projectf.model` has `public static Model of(ModelConfig)` with the exhaustive switch over `Provider`; `NONE` and `MOCK` return `Model.none()` and `Model.mock()`. Checkstyle's `noComments` allows no `///` comment on a class, so `Models` has none. `Model.of` is gone from `core`; `App` calls `Models.of`.
- `core`'s `ModelConfigTest` moved to `model` as `ModelsTest` (the same two tests, `NONE` and `MOCK`, through `Models.of`). It is the first test in `model`.
- `UiRulesTest.ONLY_THE_COMPOSITION_ROOT_REACHES_CORE_AND_MODEL` (renamed from `..._CORE`) covers `dev.projectf.core..` and `dev.projectf.model..`.
- `FenceRulesTest.ONLY_MODEL_REACHES_LANGCHAIN4J`: no class outside `dev.projectf.model` depends on `dev.langchain4j..`. It is in `FenceRulesTest` beside the other package fences, not in a new class.
- A throwaway class in `dev.projectf.ui.shell` that referenced `Models` and LangChain4j's `ChatModel` failed both rules (and the existing ports-only rule for `Models`); it was deleted before `verify`.

For later tickets: the adapters go into `dev.projectf.model` as package-private classes; `Models` is the only public class there, and `App` is the only class that may name it.

