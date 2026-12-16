# Configuration binds one `.properties` file to one record, with a hand-rolled binder

A value becomes configuration only when it varies between installations or the human says they will tune it without a code change. When the first such key exists, it is bound this way: each configuration record `<Name>Config` has one default file, `<Name>Config.properties`, whose keys are the record's component names behind the prefix `<name>.` (`ModelConfig` has `model.provider`), and a binder of about 60 lines with no library reads the record's `RecordComponent`s and fills them from `java.util.Properties`. It reads `String`, enums (in any case, `-` and `_` alike, so `openai-compatible` binds to `OPENAI_COMPATIBLE`) and `Duration` (whole seconds, `120s`); `int`, `long`, `double`, `boolean` and `Path` join with the first key that needs one. None of it is built before that key: the binder, the two-way check and the `commit-msg` `Config-Key:` rule arrive together with the first key a human names, because a ready binder invites agents to promote values to configuration, and a check with nothing to check proves nothing.

## The mechanism

- Defaults live in the owning module's resources, beside the record's package. An override file per installation lives outside the jar, since configuration by definition varies between installations: `config.properties` beside `state.properties` in the per-user app data directory (`%APPDATA%\Flashcards` on Windows, the XDG config directory elsewhere). One override file holds the keys of every record; a missing file means the defaults.
- The check runs both ways, in two layers. At runtime the binder fails fast on a missing key, an unknown key and a value it cannot read. The app does not stop on it: a Model configuration that does not bind leaves normal Sessions with no Model and shows a toast on Home naming the file and the problem. At build time one generic test binds every registered record against its default file. No key gets a test of its own.
- The app writes the override file only from the Settings screen for the Model connection. Record to text is the binder's inverse, so the spelling of enums and durations lives in one place. The write edits the file line by line: the record's keys are replaced or appended and unknown keys under its prefix removed, while comments, order and other records' keys stay; the file is replaced atomically. A Save swaps the active Model without a restart; a failed write swaps nothing. A hand edit is read at the next start; the file is not watched.
- `.githooks/commit-msg` requires a `Config-Key: <key>` trailer for each key a commit adds or changes in `src/main/resources/**/*Config.properties`. The name keeps the i18n bundles (`messages_*.properties`) out of the rule.

## Considered options

- SmallRye Config, Typesafe Config and avaje-config: rejected, a dependency and a line in every `/upgrade-deps` list for a handful of keys.
- Shipping the binder and the check in the skeleton, before any key: rejected for the reasons above.

## Consequences

- `model.timeout` brings the `Duration` branch, and the Settings screen brings the binder's inverse and the line-by-line write ([Model connection configuration](../../.scratch/ai-backend/issues/06-model-connection-configuration.md), 2026-12-16).
- The first key, `model.provider`, brought the binder (`ConfigBinder` in `core`), the generic test (`ConfigDefaultsTest`), the `Config-Key:` rule and the override file's location; the "Config as data" row in `docs/harness.md` points at the test with Kind `test`.
