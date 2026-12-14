# The `model` module talks to Providers through LangChain4j's low-level `ChatModel`

The real Model backend calls Ollama, Anthropic and OpenAI-compatible servers through LangChain4j (`langchain4j-open-ai` and `langchain4j-anthropic`, pinned once through `langchain4j-bom` in the root `dependencyManagement`). It does not write its own HTTP code, though the research recommended that. We chose a maintained library so we don't own the wire formats and each Provider's quirks, and so streaming, structured output and more Providers stay open. In return we accept 14 jars (about 7.4 MB) and a release every 2-4 weeks, which we take on purpose, not on every release. Only the plain `ChatModel.chat(ChatRequest)` API is used. AI Services, the `langchain4j` aggregate and `langchain4j-ollama` are not.

## The shape

- Inside the `model` module ([ADR 0003](0003-model-adapters-in-their-own-module.md)), one package-private class implements the `Model` port. It renders the prompt per AI action, builds the `ChatRequest` (system message, earlier Follow-ups as user and assistant turns, the reply length limit as `maxOutputTokens`, sent as `max_tokens` on every Provider) and maps every failure to `ModelException`. A small factory builds the `ChatModel` per Provider: `AnthropicChatModel`, or `OpenAiChatModel` with the Provider's endpoint for both `ollama` and `openai-compatible`. Ollama differs from OpenAI-compatible only in its defaults (`http://localhost:11434/v1`, no key). No LangChain4j type leaves `model`.
- The timeout is set per `ChatModel` instance from `model.timeout`, and a new instance is built whenever the active Model is swapped.
- Settings lists Models through `OpenAiModelCatalog` (`/v1/models`, Ollama included) and `AnthropicModelCatalog`, even though their `ModelCatalog` interface is `@Experimental`.
- LangChain4j's default `anthropic-version` is kept, and `temperature`, `top_p` and `top_k` are never set.

## Considered options

- No library (JDK `HttpClient` + Jackson, two wire adapters), the research's recommendation: smallest (3 jars, 2.3 MB), with cancel and per-call timeouts mapping directly onto the port. Rejected: we would own the wire formats.
- Spring AI 2.1.0 and the official Anthropic and OpenAI SDKs: rejected on size (120-140 MB), 10-17 convergence pins, and for the SDKs, Kotlin and breaking minor releases.
- A third adapter on Ollama's native `/api/chat`: rejected, since only `num_ctx` per request is lost through `/v1`.

## Consequences

- LangChain4j lets plain `RuntimeException`s escape `chat()` on connection refused, other I/O errors, an unparseable reply and an interrupt. So the port implementation is the one class allowed to catch `RuntimeException`, through a Checkstyle suppression scoped to it. It catches `LangChain4jException` subtypes first, restores the interrupt flag when it was set, and always throws `ModelException`. Only that class calls LangChain4j.
- `slf4j-nop` is on `ui`'s runtime classpath, so SLF4J prints no "no providers" warning. Logging waits for a decision on Diagnostics.
- Findings: `research/ai-library-for-java` and `research/provider-apis` branches; ticket `.scratch/ai-backend/issues/05-library-and-adapter-shape.md`.
