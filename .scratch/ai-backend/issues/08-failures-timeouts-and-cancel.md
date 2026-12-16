Type: grilling
Status: resolved
Blocked by: 05

# Failures, timeouts and cancel

## Question

How the adapters fail, time out and stop, with the library chosen in [Library and adapter shape](05-library-and-adapter-shape.md):

- The mapping of each Provider's errors (server down, unknown Model, bad key, rate limit, overloaded, timeout, a reply cut by the length limit) into `ModelException` messages short enough for the AI panel's tooltip; whether those messages are localized.
- That no unchecked exception escapes the port (the ViewModel catches only `ModelException`; the handoff explains why). [Library and adapter shape](05-library-and-adapter-shape.md) settled that one class catches `RuntimeException` at the LangChain4j boundary, and lists the exceptions LangChain4j throws per status.
- `model.timeout` applied per call, and whether a retry is automatic for a 429 or 529 or left to the user's Retry. LangChain4j retries twice by default, also after I/O and parse errors, ignores `retry-after` and logs a WARN per retry; `maxRetries(0)` turns it off.
- Cancel: the switch to `Future.cancel(true)` in `AiPanelViewModel` and the change to Error Prone's `Interruption` check in `config/errorprone.cfg` (the human's edit), and how the library stops an HTTP request on interrupt and restores the flag. LangChain4j runs on the JDK client, which the library research saw stop in 3 ms on an interrupt over plain HTTP only; a throwaway spike checks HTTPS and a response already streaming before this is settled. [Provider APIs](02-provider-apis.md) lists which 429s and 529s are worth retrying.

## Answer

Grilled with the human (2026-12-16); every recommendation accepted, with the human's change to the failure line (only a few causes translated, the real cause otherwise). A throwaway spike settled the interrupt facts first (LangChain4j 1.25.0, JDK 25, findings below); it lived in the session's scratchpad and is not kept.

- **The failure line.** The AI panel's line keeps the AI action and "failed" in the UI language, and the cause goes on a new line under it. Only four causes are translated, the ones the user can act on: the Provider is not reachable (connection refused, unknown host, other I/O), the API key was rejected (401, 403), no such Model or a wrong address (404, also Ollama's "Model not pulled"), no reply within the timeout (408, `HttpTimeoutException`). Every other failure (429, 5xx including 529 and Ollama's 503, other 4xx, an unparseable reply, an error inside a 200, an empty reply) shows its real cause as it came. Over translating a reason for every failure, and over today's English-only message in the tooltip.
- **`ModelException`** gets an optional reason, an enum of those four in `core.model`, and always carries a detail: the real cause, the exception's message collapsed to one line and cut to about 200 characters with `…`. With a reason the second line shows its translation and the tooltip shows the detail; without one the second line shows the detail and there is no tooltip. The existing `ModelException(String)` stays for no reason (`Model.none()`, the mock). An interrupt has no reason: the ViewModel throws away whatever arrives after a cancel. A fifth translated cause later is one enum value and one message key.
- **Settings** (the Model list and "Test connection" through `OpenAiModelCatalog` and `AnthropicModelCatalog`, which throw a raw `HttpException`) goes through the same mapping in the same boundary class, so a bad key reads alike in both places.
- **No automatic retries.** `maxRetries(0)` on every chat model and catalog; the AI panel's Retry is the only retry. LangChain4j's default retries everything twice, a spend-limit 429 and a parse error included, ignores `retry-after`, logs a WARN each time, and would stretch one call past 6 minutes at `model.timeout=120s`.
- **A reply cut by the length limit** (`finishReason` LENGTH): with text, it is returned with a last paragraph `…`, so it reads as cut with nothing to translate; with no text (Anthropic thinking can use up `max_tokens`), it fails without a reason and the detail says it hit the length limit.
- **`model.timeout`** stays LangChain4j's: it is both the connect timeout and the JDK request timeout, which counts only until the response headers arrive. For a non-streaming call Ollama, Anthropic and OpenAI send the headers when the reply is ready, so in practice it bounds the call; a body that trickles after early headers is not bounded, and `X` still cancels it. Over a watchdog that interrupts its own call after the timeout. Streaming sends headers at once, so this comes back with it.
- **Cancel.** `AiPanelViewModel` switches to `Future.cancel(true)`. Prerequisite, the human's edit: the `SuppressWarnings` module's `format` in `config/checkstyle.xml` exempts the `Interruption` key, and the one method that cancels carries `@SuppressWarnings("Interruption")`; Error Prone's check stays an error everywhere else. Over `-Xep:Interruption:OFF` in `config/errorprone.cfg` (switches it off everywhere) and `-XepExcludedPaths` (every check off for the file). The implementation ticket that makes the switch needs the human for that line.
- **Recognising an interrupt.** It never arrives as a `LangChain4jException`, so the boundary class checks `Thread.currentThread().isInterrupted()` before mapping anything and throws `ModelException` without a reason; the flag is already set again.

Spike facts (LangChain4j 1.25.0, a virtual thread, `Future.cancel(true)` 1 s into the call):

| Case | Cancel → call returns | What escapes | Flag set after |
|---|---|---|---|
| HTTP, server waits 30 s before headers | 2 ms | `RuntimeException("Interrupted during action execution")` ← `RuntimeException` ← `InterruptedException` | yes |
| HTTPS (self-signed), server waits 30 s | 2 ms | the same | yes |
| HTTP, headers at once, body 1 byte per 500 ms | 2 ms | the same | yes |
| The trickle with `timeout(2s)`, no cancel | (none) | no exception: the reply came after 110 s | no |

The server sees the connection closed in every cancelled case, so a cancel stops the tokens. `JdkHttpClient.execute` catches `InterruptedException`, calls `Thread.currentThread().interrupt()` and throws `new RuntimeException(e)`; `RetryUtils.withRetry` wraps it once more when the flag is set. `OpenAiChatModel` passes `timeout` as both `connectTimeout` and `readTimeout`, and `JdkHttpClient` sets `readTimeout` as `HttpRequest.timeout`. Passing our own JDK `httpClientBuilder` turns off the forced HTTP/1.1 for `http://` addresses; it made no difference to interrupts.
