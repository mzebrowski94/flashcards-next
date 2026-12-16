Type: grilling
Status: resolved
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

## Answer

Grilled with the human (2026-12-16); every recommendation accepted except a default Model name, which no Provider gets.

- **Spelling.** `ModelConfig.Provider` is `NONE`, `MOCK`, `OLLAMA`, `ANTHROPIC`, `OPENAI_COMPATIBLE`; the file says `openai-compatible`. The binder reads every enum in any case with `-` and `_` alike, and its error lists the values in lower case with hyphens. Over `openai_compatible` in the file or a spelling declared per constant.
- **Defaults per Provider** live in `core`, as fields of the `Provider` constants, so the Settings screen's ViewModel can show them and reset to them: Ollama `http://localhost:11434/v1`, Anthropic `https://api.anthropic.com/v1/`, OpenAI-compatible none. No Provider has a default Model name: a name in code ages, and the Settings screen lists the Provider's Models. Switching the Provider resets the name to blank.
- **Blank values.** A blank `model.endpoint` means the Provider's default address. A blank address for `openai-compatible`, or a blank `model.name` for `ollama`, `anthropic` or `openai-compatible`, is a configuration problem: one check on `ModelConfig` in `core`, called by `App` at start (the same path as a file that does not bind: the toast on Home and no Model) and by the Settings screen's ViewModel (Save is refused). `none` and `mock` ignore both values. "The first installed Model" is rejected: it needs a call to the Provider at start.
- **`model.timeout`.** A `Duration` branch in `ConfigBinder`: digits followed by `s`, positive (`120s`); other units join when a key needs them. The default file gets `model.timeout=120s`. Over ISO-8601 (`PT2M`, unreadable by hand) and a bare number (no unit).
- **Writing.** Only the Settings screen's ViewModel writes, through a new port in `viewmodel` (like `StateStore`) that `ConfigFile` in `ui` implements. Record to text is the binder's inverse in `core` (`ConfigBinder.properties(record)`), so the spelling of enums and `120s` lives in one place and one generic test checks the round trip. The file is edited line by line: existing `model.*` lines are replaced, missing ones appended, unknown `model.*` keys removed (the screen owns the prefix); comments, order and other records' keys stay. Every `model.*` key is written; a blank address stays blank, so it keeps following the default. The write is atomic: a temporary file beside it, then `Files.move` with `ATOMIC_MOVE` and `REPLACE_EXISTING`. Over `Properties.store` on the whole file, as `StateFile` does, which drops a hand edit's comments.
- **Reload.** Save builds a `ModelConfig` from the screen's fields (the file is not read again), checks it, writes the file, and only then applies the `Function<ModelConfig, Model>` and swaps the session Model in `AiPanelViewModel`, as [Model module and its fence](04-model-module-and-fence.md) decides. When the write fails nothing is swapped: the screen keeps the entered values and shows the error with the file's path, so the file and the running app never disagree. Over swapping anyway until the next start. A file that does not bind at start keeps today's path (the toast on Home, no Model); the Settings screen then opens with the defaults, says the file had a problem, and Save overwrites the `model.*` lines. A hand edit is read at the next start.
- **ADR 0001** is amended, not superseded: the Settings screen writes the file, and the `Duration` branch joined. The implementation commit carries `Config-Key: model.timeout` and `Config-Key: model.provider` (new values), and a `Decision:` for the hyphenated spelling.
