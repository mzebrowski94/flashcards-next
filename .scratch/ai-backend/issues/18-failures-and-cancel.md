Type: task
Status: ready-for-agent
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
