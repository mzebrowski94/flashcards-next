Type: grilling
Status: ready-for-human

# Model module and its fence

## Question

The shape of the new Maven module `model` that holds the Provider adapters, with the `Model` port staying in `core`:

- Its name and packages, and what it depends on (`core` only, plus the library of [Library and adapter shape](05-library-and-adapter-shape.md)).
- Where `Model.of(ModelConfig)` goes: today a static factory on the port in `core`, which cannot reach adapters in a module that depends on `core`. `none()` and `mock()` may stay in `core`.
- The ArchUnit rules in `architecture`: only `ui` (the composition root `App`) reaches `model`; `viewmodel` never does; `FenceRulesTest` for the new packages.
- How the active Model is swapped at run time when the Settings screen saves: `AiPanelViewModel` takes its normal Sessions' Model in the constructor today. A holder in `core` or `viewmodel`? What happens to requests already running on the old Model?

Consult the `codebase-design` skill. Likely an ADR: a new module is hard to reverse.
