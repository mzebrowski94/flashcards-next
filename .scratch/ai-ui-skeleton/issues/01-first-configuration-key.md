Type: task
Status: ready-for-human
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
