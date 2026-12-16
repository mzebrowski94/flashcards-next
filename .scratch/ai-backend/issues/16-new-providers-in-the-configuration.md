Type: task
Status: ready-for-agent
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
