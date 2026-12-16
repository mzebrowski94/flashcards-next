Type: task
Status: ready-for-agent
Blocked by: 19

# Windows Credential Manager adapter

## Question

The native `CredentialStore` of [Where the key lives](07-where-the-key-lives.md): an FFM adapter in `ui` beside `StateFile` and `ConfigFile`, over `CredWriteW`, `CredReadW`, `CredDeleteW` and `CredFree`, a generic credential named `Flashcards/<provider>` in the file's spelling. `available()` is true on Windows when the calls work; elsewhere `App` keeps the unavailable store. `--enable-native-access=ALL-UNNAMED` joins `javafx.graphics` in `ui/pom.xml`, in the exec arguments and the surefire `argLine`.

## Done when

- An integration test in `ui`, `@EnabledOnOs(WINDOWS)`, writes, reads and deletes a throwaway entry (not `Flashcards/anthropic`).
- `exec:exec@run` starts with no native-access warning.
- Hand check by the human: a key saved through the adapter shows in Windows Credential Manager as `Flashcards/anthropic` (in [Settings: the API key](23-settings-the-api-key.md) at the latest).
- `CLAUDE.md` "Done" holds.
