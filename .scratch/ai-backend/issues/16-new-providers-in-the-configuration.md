Type: task
Status: resolved
Blocked by: 15

# New Providers in the configuration

## Question

The configuration side of [Model connection configuration](06-model-connection-configuration.md), before any adapter exists:

- `ModelConfig.Provider` gains `OLLAMA`, `ANTHROPIC`, `OPENAI_COMPATIBLE`, each with its default address as a field (Ollama `http://localhost:11434/v1`, Anthropic `https://api.anthropic.com/v1/`, OpenAI-compatible none). No default Model name.
- `ConfigBinder` reads every enum in any case with `-` and `_` alike (`openai-compatible`), and its error lists the values in lower case with hyphens.
- A `Duration` branch in `ConfigBinder`: digits followed by `s`, positive. `ModelConfig` gets `timeout`; the default file gets `model.timeout=120s`.
- One check on `ModelConfig` in `core`: a blank address for `openai-compatible`, or a blank `model.name` for the three real Providers, is a configuration problem; `none` and `mock` ignore both. `App` calls it at start, on the path a file that does not bind takes (Home's toast, no Model).
- Until [Ollama and OpenAI-compatible replies](17-ollama-and-openai-compatible-replies.md) and [Anthropic and its API key](19-anthropic-and-its-api-key.md), `Models.of` returns `Model.none()` for the three new Providers.

## Done when

- `ConfigBinderTest`: hyphen and underscore spellings in any case, the error's list of values, `120s` and the refusals (`0s`, `120`, `2m`).
- `ModelConfigTest`: each blank-value case refused or accepted as above.
- A start with `model.provider=ollama` and a blank `model.name` shows Home's toast (the test that covers today's toast path).
- [ADR 0001](../../../docs/adr/0001-config-binding.md) amended: the `Duration` branch and the enum spelling.
- The commit carries `Config-Key: model.timeout`, `Config-Key: model.provider` (new values) and `Decision: the file spells openai-compatible with a hyphen and the binder reads - and _ alike (over openai_compatible in the file or a spelling declared per constant)`.
- `CLAUDE.md` "Done" holds.

## Answer

The configuration knows the three real Providers; none of them connects a Model yet.

- `ModelConfig.Provider` is `NONE`, `MOCK`, `OLLAMA`, `ANTHROPIC`, `OPENAI_COMPATIBLE`; each constant carries `defaultEndpoint()` (Ollama `http://localhost:11434/v1`, Anthropic `https://api.anthropic.com/v1/`, the others `""`). No default Model name.
- `ConfigBinder` reads an enum in any case with `-` and `_` alike; its error lists the values in lower case with hyphens (`none, mock, ollama, anthropic, openai-compatible`). The spelling is the binder's private `spelling(Enum)`, for the inverse of [Writing the configuration](21-writing-the-configuration.md) to reuse.
- A `Duration` branch: `[0-9]{1,18}s`, above zero (18 digits so a `long` cannot overflow); `0s`, `120` and `2m` are refused with "expected whole seconds above zero, such as 120s". `ModelConfig` has `Duration timeout`; the default file has `model.timeout=120s`.
- `ModelConfig.check()` throws `ConfigException`: "model.endpoint is blank and the Provider has no default address" (OpenAI-compatible), then "model.name is blank; the Provider needs the name of a Model" (the three real Providers); `NONE` and `MOCK` return at once. The messages do not spell the Provider: `FenceRulesTest` forbids `core.model` from calling a class in `core.config`, so `ModelConfig` cannot reach the binder's spelling, and copying it would put the spelling in two places. The toast shows the file's path and `model.provider` beside it is what the user reads.
- `App` binds, calls `check()`, then `Models.of`; a failed check takes the path of a file that does not bind (Home's toast, no Model). `AppTest.aStartWithOllamaAndABlankModelNameShowsTheToastOnHome` starts a second `App` on its own `Stage` with such a file; TestFX is allowed only in `AppTest`, and before this no test covered the path from the file to the toast.
- `Models.of` returns `Model.none()` for `OLLAMA`, `ANTHROPIC` and `OPENAI_COMPATIBLE`; `model.timeout` is bound but used by nobody yet.
- ADR 0001 already described the spelling and the `Duration` branch (amended while grilling); it now also names `ModelConfig.check()` beside the runtime check, and its Consequences say the branch and the spelling arrived with this ticket.

Next: [Settings: reach it and Save](22-settings-reach-it-and-save.md) refuses Save through the same `ModelConfig.check()`; if its error line should name the Provider, the fence needs the spelling where `viewmodel` and `core.model` may reach it (an enum method on `Provider`, say, with the binder calling it), which is a choice for [Writing the configuration](21-writing-the-configuration.md).
