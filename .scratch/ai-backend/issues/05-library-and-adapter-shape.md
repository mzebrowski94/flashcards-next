Type: grilling
Status: resolved
Blocked by: 01, 02

# Library and adapter shape

## Question

Which library does the `model` module use, and how many adapters are there: one per Provider, or Ollama served by the OpenAI-compatible adapter with Ollama's own defaults and Model list? Decide from the findings of [AI library for Java](01-ai-library-for-java.md) and [Provider APIs](02-provider-apis.md). The dependency enters through this HITL ticket. Questions the research left for the human: the size budget for the packaged app, owning two wire formats against LangChain4j's release pace, and Jackson 2 or 3 if no library is chosen. An ADR: the library is hard to reverse.

## Answer

Resolved with the human on 2026-12-14. ADR [`docs/adr/0002-langchain4j-for-the-model-backend.md`](../../../docs/adr/0002-langchain4j-for-the-model-backend.md) holds the decision and why.

- **Library: LangChain4j 1.25.0**, over writing our own HTTP code (the research's recommendation). Someone else owns the wire formats and Provider quirks, and streaming, structured output and more Providers stay open. Only `langchain4j-open-ai` and `langchain4j-anthropic`, through the low-level `ChatModel.chat(ChatRequest)` API, pinned with `langchain4j-bom` in the root `dependencyManagement` and upgraded on purpose. No AI Services, no `langchain4j-ollama`. The size budget and Jackson 2 or 3 drop out: LangChain4j brings Jackson 2.23, and the total is about 7.4 MB with 0 convergence conflicts.
- **Adapters.** One `Model` implementation in `model` over LangChain4j's `ChatModel`. It renders prompts, builds the `ChatRequest` (system message, Follow-ups as user and assistant turns) and maps failures. A per-Provider factory builds `AnthropicChatModel` or `OpenAiChatModel`. `ollama` and `openai-compatible` share `OpenAiChatModel`, and Ollama differs only in its defaults (`http://localhost:11434/v1`, no key, so the key is `null`, never blank). No LangChain4j type leaves `model`.
- **Model list.** `OpenAiModelCatalog` (`/v1/models`, Ollama included, not `/api/tags`) and `AnthropicModelCatalog`.
- **Timeout.** Per `ChatModel` instance from `model.timeout`, rebuilt on every swap of the active Model.
- **Wire details.** The reply length limit goes as `maxOutputTokens` (`max_tokens`) on every Provider. LangChain4j's default `anthropic-version` (`2023-06-01`) stays. `temperature`, `top_p` and `top_k` are never set.
- **The `RuntimeException` boundary.** `chat()` and the catalogs let plain `RuntimeException`s escape on connection refused, other I/O errors, an unparseable reply and an interrupt (`JdkHttpClient`, `JacksonProviderJsonCodec`, `RetryUtils`). The port implementation is the one class allowed to catch `RuntimeException`: a Checkstyle suppression scoped to it, added by the implementation ticket, plus a check that only that class calls LangChain4j. It catches `LangChain4jException` subtypes first, restores the interrupt flag when it was set, and always throws `ModelException`.
- **Logging.** `slf4j-nop` at runtime scope in `ui`, until Diagnostics decides.

Facts handed on, from the LangChain4j 1.25.0 source:
- Both models retry twice by default (500 ms × 1.5^n). They retry everything not `NonRetriableException`, including I/O and parse errors, ignore `retry-after`, and log a WARN per retry. `maxRetries(0)` turns that off. For [Failures, timeouts and cancel](08-failures-timeouts-and-cancel.md).
- `AnthropicChatModel` and `AnthropicModelCatalog` throw `IllegalArgumentException` at `build()` on a blank key. For [Where the key lives](07-where-the-key-lives.md).
- HTTP status mapping: 401/403 `AuthenticationException`, 404 `ModelNotFoundException`, 408 and `HttpTimeoutException` `TimeoutException`, 429 `RateLimitException`, 5xx (including 529) `InternalServerException`, other 4xx `InvalidRequestException`. The catalogs map nothing and throw a raw `HttpException`.
