Type: task
Status: resolved
Blocked by: 04

# First configuration key: the Model connection

## Question

Make the Model connection the app's first configuration, as ADR `docs/adr/0001-config-binding.md` prescribes, and let it choose the Model for normal Sessions. HITL because it edits `.githooks/commit-msg`, a guarded path an AFK session cannot write.

- A record `ModelConfig` with `provider` (`none` | `mock`, default `none`), `endpoint` and `name` (blank by default, read but unused until the backend). Keys `model.provider`, `model.endpoint`, `model.name`, defaults in the owning module's resources.
- Everything ADR 0001 says arrives with the first key: the hand-rolled binder, the generic test binding every registered record against its default file, the `Config-Key:` rule in `.githooks/commit-msg`, and the `docs/harness.md` "Config as data" row pointing at the test.
- The override file lives next to `state.properties`: `config.properties` in the per-user app data directory (`StateFile.location` decides the directory). A missing override file means defaults.
- `App` picks `MockModel` for normal Sessions when `model.provider=mock`, otherwise `NoModel`. The Demo session keeps `MockModel` whatever the file says.
- The AI panel's disconnected message names the key to set.

## Done when

- The generic test passes, and fails on a missing or an unknown key.
- A commit adding a key without `Config-Key:` is rejected by the hook.
- With `model.provider=mock` in the override file, a normal Session's AI panel starts expanded and connected; without it, collapsed and disconnected.
- [backend-handoff.md](../backend-handoff.md) has the final keys, the file location and how a new provider is added.
- `CLAUDE.md` "Done" holds, with a `Config-Key:` trailer per key.

## Answer

The Model connection is the app's first configuration, bound as ADR 0001 prescribes, with the human's answers to four questions the ticket left open (2026-12-03):

- **Hook scope.** A record `<Name>Config` has its default file `<Name>Config.properties` beside its package in resources; `.githooks/commit-msg` wants a `Config-Key: <key>` trailer for each key a commit adds or changes in `src/main/resources/**/*Config.properties`, so the i18n bundles stay out. ADR 0001 now says so.
- **Key names.** The prefix comes from the record's name: `ModelConfig` has `model.provider`, `model.endpoint`, `model.name`, in the default file and in `config.properties` alike.
- **Binder types.** `ConfigBinder` (`core.config`) reads `String` and enums (any case); any other component type fails, naming it. The other ADR types join with the key that needs one.
- **A bad override file** (unknown key, a provider that does not exist, an unreadable file) does not stop the app: normal Sessions get no Model, and Home shows a toast ("The Model is not configured properly") with the file and the binder's message, until dismissed. A missing file, missing keys or `model.provider=none` are fine and show nothing.

What was built:

- `ModelConfig(Provider provider, String endpoint, String name)` in `core.model`, `Provider` `NONE` | `MOCK`; defaults `none` and blank in `core/src/main/resources/dev/projectf/core/model/ModelConfig.properties`. `Model.of(ModelConfig)` picks `Model.mock()` or `Model.none()` with an exhaustive switch.
- `ConfigBinder.bind(type, overrides)` loads the record's default file and fails (`ConfigException`, checked) on a key the defaults lack, a key in the defaults or the overrides that is no component, and a value outside the enum.
- `ConfigFile` (`ui`) reads `config.properties` beside `state.properties` (`StateFile.location` decides the directory); a missing file is no overrides. `App` binds `ModelConfig` and passes `Model.of(…)` as the normal Sessions' Model; the Demo session keeps `Model.mock()`.
- The generic test `architecture/…/ConfigDefaultsTest` binds every main-code record named `*Config` against its default file, and fails on a `*Config.properties` default file with no record. Checked by hand: it fails on a missing key, an unknown key and an orphan file. The hook was checked in a throwaway repo: it rejects a key with no trailer, or one trailer for two keys, and passes a bundle change.
- `docs/harness.md` "Config as data" points at the test and the hook, Kind `test`.
- The disconnected message already named the key (`ai.connectHint`, ticket 05).
- Tests: `ConfigBinderTest`, `ModelConfigTest` (defaults → not connected, `mock` → connected), `ConfigFileTest`, the toast in `HomeViewModelTest`. Not tested: `App`'s glue; the toast was not seen on screen.

