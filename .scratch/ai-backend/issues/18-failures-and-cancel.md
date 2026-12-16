Type: task
Status: resolved
Session: 75945107-7fc5-4566-8073-51c322973034
Blocked by: 17

# Failures and Cancel

## Question

The failure and cancel side of [Failures, timeouts and cancel](08-failures-timeouts-and-cancel.md):

- `ModelException` gets an optional reason, an enum in `core.model` of four causes (not reachable, key rejected, no such Model or wrong address, no reply within the timeout), and always a detail: the real cause, collapsed to one line and cut to about 200 characters with `…`. `ModelException(String)` stays, with no reason.
- `ProviderModel` maps every failure: it checks `Thread.currentThread().isInterrupted()` first (an interrupt: no reason, flag kept), then the `LangChain4jException` subtypes and the I/O causes to the four reasons, everything else to no reason with its real cause. A LENGTH reply with no text fails with no reason, the detail saying it hit the length limit.
- The AI panel's failure line keeps the AI action and "failed" in the UI language; the cause goes on a new line: with a reason its translation (the wording of [Settings screen](11-settings-screen.md)'s Test connection results, e.g. "Ollama is not reachable at http://localhost:11434/v1."), with the detail in the tooltip; without one the detail, no tooltip.
- `AiPanelViewModel` cancels with `Future.cancel(true)`; the one method that cancels carries `@SuppressWarnings("Interruption")` (the Checkstyle exemption is in place). A reply after a cancel stays dropped.

## Done when

- `model` tests on the fake server: connection refused, 401, 404, a timeout, 429 and an unparseable body, each to its reason (or none) and detail; a call interrupted while the server holds its headers throws at once, with no reason and the flag set.
- ViewModel tests: the two-line failure with and without a reason, the tooltip only with one, in both languages; a cancelled real call (a stub Model that blocks until interrupted) returns its thread.
- `CLAUDE.md` "Done" holds.

## Answer

Built by AFK (2026-12-16).

- **`ModelException`** (`core.model`) has a nested enum `Reason` (`NOT_REACHABLE`, `KEY_REJECTED`, `NO_SUCH_MODEL`, `TIMED_OUT`) and a new constructor `ModelException(detail, reason, connection)`: the `ModelConfig` it failed on travels with the reason, so the panel can name the Provider, its address, the Model and the timeout. `reason()` and `connection()` are `Optional`; `detail()` is the message collapsed to one line and cut to 200 characters ending in `…`. `ModelException(String)` stays, with no reason. `ModelConfig.address()` gives the address or the Provider's default (`ChatModels` and `check()` use it).
- **`ProviderModel`** gets its `ModelConfig` from `Models.of`. On a `RuntimeException` it checks `Thread.currentThread().isInterrupted()` first (no reason, the flag stays set), then walks the cause chain: `AuthenticationException` → key rejected; `ModelNotFoundException` → no such Model; `HttpConnectTimeoutException`, `UnresolvedModelServerException`, `SocketException` (`ConnectException` included), `UnknownHostException`, `UnresolvedAddressException` → not reachable; LangChain4j's `TimeoutException` (408) and `HttpTimeoutException` → timed out; anything else (429, 5xx, other 4xx, an unparseable body) has no reason. The detail is the first message in the chain that is not just its cause's `toString()`, else the first checked exception's `toString()` (a refused connection: `java.net.ConnectException`; a timeout: `request timed out`; a 4xx/5xx: the server's error body; an unparseable body: Jackson's `Unexpected character …`). A reply with no text fails without a reason; with `finishReason` LENGTH the detail says it hit the length limit.
- **`model.timeout`** bounds the wait for the headers: the test holds them past a 300 ms timeout and gets `TIMED_OUT`. That settles the doubt in [Ollama and OpenAI-compatible replies](17-ollama-and-openai-compatible-replies.md)'s `Next:` in favour of the spike in [Failures, timeouts and cancel](08-failures-timeouts-and-cancel.md).
- **AI panel**: `errorText()` is the first line only, "Mnemonic failed." / "Mnemotechnika się nie udała." (every `ai.*.failed` key lost its ": the Model did not answer."). The new `errorCause()` is the second line: with a reason its translation (`ai.cause.notReachable`, `keyRejected`, `noSuchModel`, `timedOut`, worded as on the Settings screen, the Provider through `ai.provider.*`, "The OpenAI-compatible server" / "Serwer zgodny z OpenAI"), else the detail. `errorDetail()` is the detail only when there is a reason, and the View installs its tooltip on the second line only then. A Follow-up's error row shows the same cause text, re-rendered when the language changes.
- **Cancel**: `Request.cancel` calls `Future.cancel(true)` under `@SuppressWarnings("Interruption")`; a reply or failure arriving after it is still dropped by `pending.remove`. A ViewModel test runs a stub Model on a real virtual thread that blocks until interrupted and sees the thread return.
- **Glossary**: **Failure reason**.

Next: The model test that interrupts a call also carries `@SuppressWarnings("Interruption")` (`ProviderModelTest.aCallInterruptedWhileTheServerHoldsItsHeadersStopsAtOnce`): an interrupt cannot be tested otherwise, and the Checkstyle exemption allows the key anywhere; the human may want the exemption narrowed to `AiPanelViewModel.java` and this test. "Other I/O" is only partly mapped to not reachable: a plain `IOException` (e.g. a server that closes without a reply) has no reason, because Jackson's parse errors are `IOException`s too and `model` does not depend on Jackson. [Settings: Model list and Test connection](24-settings-model-list-and-test-connection.md) should reuse `ProviderModel`'s mapping for the catalogs' `HttpException`, as [Failures, timeouts and cancel](08-failures-timeouts-and-cancel.md) settled.
