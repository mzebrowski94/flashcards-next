Type: task
Status: ready-for-agent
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
