Type: task
Status: resolved
Blocked by: 16

# Writing the configuration

## Question

The write side of [Model connection configuration](06-model-connection-configuration.md), before the screen that uses it:

- `ConfigBinder.properties(record)` in `core`, the binder's inverse: enums in lower case with hyphens, `Duration` as `120s`, every component written, a blank value blank.
- A port in `viewmodel` (like `StateStore`) that writes a record's lines; `ConfigFile` in `ui` implements it line by line: existing `model.*` lines replaced, missing ones appended, unknown `model.*` keys removed; comments, order and other keys kept. Atomic: a temporary file beside it, then `Files.move` with `ATOMIC_MOVE` and `REPLACE_EXISTING`. A failure surfaces with the file's path.

## Done when

- One generic round-trip test: `properties` then binding gives the same record, for `ModelConfig` and every record the binder binds.
- `ConfigFileTest`: a hand-edited file keeps its comments, order and other keys; an unknown `model.*` key goes; a missing one is appended; a read-only file fails with its path and is unchanged.
- [ADR 0001](../../../docs/adr/0001-config-binding.md) amended: the Settings screen writes the file through the binder's inverse.
- `CLAUDE.md` "Done" holds.

## Answer

The configuration can be written; nothing writes it yet.

- `ConfigBinder.properties(Record)` in `core` is the binder's inverse: a `SequencedMap<String, String>` of every component's key in component order, enums through the same private `spelling` as the binder's error (`openai-compatible`), `Duration` as `120s`, a `String` as it is (blank stays blank). A `Duration` that is not whole seconds above zero is refused with the binder's own message, so what is written always binds.
- `ConfigFile.write(SequencedMap<String, String>)` in `ui` edits the file line by line: logical lines (continuations joined, keys read by `Properties.load` on the line itself) whose key is written are replaced in place, a duplicate dropped, a key under a written prefix (`model.`) that is not written removed, and the missing keys appended in component order; comments, blank lines, order and other keys stay as they were. Values are escaped only where `Properties` needs it (`\`, line breaks, tab, form feed, a leading space), so `http://localhost:11434/v1` stays readable. A missing file and its directory are created. The text goes to a temporary file beside it, then `Files.move` with `ATOMIC_MOVE` and `REPLACE_EXISTING`; a read-only file is refused before anything is written (`Files.move` on Linux would replace it), and every failure is a `ConfigException` "Cannot write <path>: <cause>", the temporary file deleted.
- The port is `ConfigStore` in `viewmodel.shell`: `void save(Record config) throws ConfigException`. `ConfigFile` does not implement it: `FenceRulesTest` lets only the composition root `App` call `ConfigBinder` (a class in another package), so `ConfigFile` cannot reach the inverse. `ConfigFile.write` mirrors `ConfigFile.load`, and `App` joins file and binder for writing as it already does for reading: `config -> configFile.write(ConfigBinder.properties(config))`. Nothing calls the port yet, so `App` does not build it.
- Tests: `ConfigDefaultsTest.everyConfigRecordBindsBackFromWhatTheInverseWrites` (the generic round trip over every `*Config` record, `ModelConfig` included, from its defaults); `ConfigBinderTest` for the spelling, a hyphenated enum round trip and the refused `Duration`; `ConfigFileTest` for a hand-edited file, an unknown and a missing `model.*` key, a value that loads back as written, and a read-only file.
- ADR 0001's Consequences name the inverse, the write and the port.

Next: [Settings: reach it and Save](22-settings-reach-it-and-save.md) builds the port in `App` as above and passes it to the Settings ViewModel; its failed-write test can use a `ConfigStore` lambda that throws. The Provider-spelling question from [New Providers in the configuration](16-new-providers-in-the-configuration.md) stays open: the spelling is still private to `ConfigBinder`.
