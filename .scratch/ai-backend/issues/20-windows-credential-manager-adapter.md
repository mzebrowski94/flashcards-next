Type: task
Status: resolved
Session: 2bf77695-0568-4de1-b612-2957511c6c68
Blocked by: 19

# Windows Credential Manager adapter

## Question

The native `CredentialStore` of [Where the key lives](07-where-the-key-lives.md): an FFM adapter in `ui` beside `StateFile` and `ConfigFile`, over `CredWriteW`, `CredReadW`, `CredDeleteW` and `CredFree`, a generic credential named `Flashcards/<provider>` in the file's spelling. `available()` is true on Windows when the calls work; elsewhere `App` keeps the unavailable store. `--enable-native-access=ALL-UNNAMED` joins `javafx.graphics` in `ui/pom.xml`, in the exec arguments and the surefire `argLine`.

## Done when

- An integration test in `ui`, `@EnabledOnOs(WINDOWS)`, writes, reads and deletes a throwaway entry (not `Flashcards/anthropic`).
- `exec:exec@run` starts with no native-access warning.
- Hand check by the human: a key saved through the adapter shows in Windows Credential Manager as `Flashcards/anthropic` (in [Settings: the API key](23-settings-the-api-key.md) at the latest).
- `CLAUDE.md` "Done" holds.

## Answer

Built by AFK (2026-12-16), finished in an attended session after the human allowed the suppression.

- **`WindowsCredentialStore`** (`ui`, beside `StateFile`): a `CredentialStore` over `CredWriteW`, `CredReadW`, `CredDeleteW` and `CredFree` from `Advapi32`, through FFM. A generic credential named `Flashcards/<provider>` in the file's spelling (`Flashcards/anthropic`, `Flashcards/openai-compatible`); the key is stored as UTF-16LE with `CRED_PERSIST_LOCAL_MACHINE`. `GetLastError` comes through `Linker.Option.captureCallState`. Deleting a missing entry (`ERROR_NOT_FOUND`) is no failure; any other failed write or delete throws `IOException` with the Windows error code. `available()` is true.
- **`forSystem(osName)`** gives the adapter on Windows when `Advapi32` links, else `CredentialStore.none()`; `App` passes `WindowsCredentialStore.forSystem(System.getProperty("os.name"))` to `Models`. `open(prefix)` takes another prefix, so tests use a throwaway `Flashcards-test-<uuid>/`.
- Downcalls go through `MethodHandleProxies.asInterfaceInstance` over four public nested interfaces, not `MethodHandle.invokeExact`, whose `throws Throwable` Checkstyle's `IllegalCatch` and `IllegalThrows` forbid.
- **Suppression**: the class carries `@SuppressWarnings("restricted")`, since `-Xlint:all -Werror` makes every restricted FFM call a compile error. `config/checkstyle.xml` allows the `SuppressWarnings` check for this one file, a sibling of the `ProviderModel.java` filter. Any other class with FFM calls needs its own exemption from the human.
- `ui/pom.xml`: `--enable-native-access=javafx.graphics,ALL-UNNAMED` in the exec arguments and the surefire `argLine`.
- `WindowsCredentialStoreTest`: on Windows, saves twice, reads, deletes and reads again on a throwaway entry, and deletes a missing entry; on any system, another OS gets an unavailable store.
- Checked: `verify.sh` passes; `./mvnw -q -Prun -pl ui -am package -DskipTests` opened the app and printed nothing, so there was no native-access warning.
- Still open: the human's hand check that a saved key shows in Windows Credential Manager as `Flashcards/anthropic`, at the latest in [Settings: the API key](23-settings-the-api-key.md).

## Comments

- 2026-12-16, AFK: blocked. The adapter is written and works, but it cannot pass `verify` without a guarded edit to `config/checkstyle.xml`. Every FFM call it needs (`SymbolLookup.libraryLookup`, `Linker.downcallHandle`, `MemorySegment.reinterpret`) is a restricted method. javac reports each one under `-Xlint:restricted`, and the root `pom.xml` (`-Xlint:all -Werror`) turns those reports into a compile error. The one narrow fix is `@SuppressWarnings("restricted")` on the adapter class, but Checkstyle's `SuppressWarnings` check allows only `Interruption`, and allowing a suppression is the human's decision (its message says so). Turning off `-Xlint:restricted` in `ui/pom.xml` would get round the same rule for the whole module, so I did not do it. To unblock: make the edit below, then `git stash apply` the stash and run `verify`.
  Stash: `afk blocked: .scratch/ai-backend/issues/20-windows-credential-manager-adapter.md` (`168cf22`). It holds:
  - `WindowsCredentialStore` in `ui` beside `StateFile`. It already carries `@SuppressWarnings("restricted")`. It calls `CredWriteW`, `CredReadW`, `CredDeleteW` and `CredFree` from `Advapi32` on a generic credential named `Flashcards/<provider>` in the file's spelling. The key is stored as UTF-16LE with `CRED_PERSIST_LOCAL_MACHINE`. `GetLastError` is captured through `Linker.Option.captureCallState`. Deleting a missing entry (`ERROR_NOT_FOUND`) is no failure, and any other failed write or delete throws `IOException` with the Windows error code. `forSystem(osName)` gives the adapter on Windows when `Advapi32` links, and `CredentialStore.none()` otherwise. `available()` is true for the adapter.
  - Downcalls go through `MethodHandleProxies.asInterfaceInstance` over four small public nested interfaces, not through `MethodHandle.invokeExact`. `invokeExact` declares `throws Throwable`, which Checkstyle's `IllegalCatch` and `IllegalThrows` forbid, and a downcall throws no checked exception.
  - `App` passes `WindowsCredentialStore.forSystem(System.getProperty("os.name"))` to `Models`.
  - `ui/pom.xml`: `--enable-native-access=javafx.graphics,ALL-UNNAMED` in the exec arguments and in the surefire `argLine`.
  - `WindowsCredentialStoreTest`: `@EnabledOnOs(WINDOWS)`, it saves twice, reads, deletes and reads again on a throwaway entry `Flashcards-test-<uuid>/anthropic`, and deletes a missing entry. A third test checks that another system gets an unavailable store.
  Checked before blocking: with Checkstyle and Spotless skipped (`./mvnw -o -pl ui -am install -Dcheckstyle.skip -Dspotless.check.skip -Dtest='WindowsCredentialStoreTest,AppTest'`), every test passes on this Windows machine and the surefire output has no native-access warning. Not checked yet: the full `verify` (Checkstyle and formatting on the new file), and `exec:exec@run` starting with no warning.

  Next: The guarded edit in `config/checkstyle.xml`, a sibling of the existing `IllegalCatch` filter for `ProviderModel.java`:

  ```xml
  <module name="SuppressionSingleFilter">
    <property name="checks" value="SuppressWarnings"/>
    <property name="files" value="ui[\/]src[\/]main[\/]java[\/]dev[\/]projectf[\/]ui[\/]WindowsCredentialStore\.java$"/>
  </module>
  ```

  The alternative is `-Xlint:all,-restricted` in the root `pom.xml`, which is broader. After the edit, a fresh session can finish with: "Resume `.scratch/ai-backend/issues/20-windows-credential-manager-adapter.md`: set it to `claimed`, `git stash apply 168cf22`, run `bash .claude/scripts/verify.sh`, check that `./mvnw -q -Prun -pl ui -am package -DskipTests` starts with no native-access warning, then resolve it under the afk-ticket steps."
