Type: grilling
Status: ready-for-human
Blocked by: 04

# Model connection configuration

## Question

How the Model connection is configured, written and reloaded, building on ADR `docs/adr/0001-config-binding.md` and the flat keys settled while charting (`model.provider`, `model.endpoint`, `model.name`, `model.timeout`):

- The `Provider` constants and how they are spelled in the file (`openai-compatible` against an enum constant `OPENAI_COMPATIBLE`).
- Each Provider's default endpoint, where those defaults live, and what a blank `model.endpoint` or `model.name` means per Provider (is a blank name for Ollama an error, or the first installed Model?).
- The `Duration` branch of `ConfigBinder` and how `model.timeout` is written (`120s`, `PT2M`, seconds as a number).
- Writing `config.properties` from the app: who writes it, whether hand-written comments and unknown keys survive, what happens on a write failure.
- Reloading without a restart: the Settings screen saves, the binder runs again, and the active Model is swapped as [Model module and its fence](04-model-module-and-fence.md) decides. A bad file at start still means no Model and the toast on Home.
- What changes in ADR 0001 (it says the file is read once at start) and the `Config-Key:` trailers for the new and changed keys.
