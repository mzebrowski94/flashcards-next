Type: task
Status: ready-for-agent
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
