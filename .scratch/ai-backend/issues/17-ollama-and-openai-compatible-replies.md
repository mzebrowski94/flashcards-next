Type: task
Status: ready-for-agent
Blocked by: 16

# Ollama and OpenAI-compatible replies

## Question

The first real Model: `ProviderModel` in `dev.projectf.model`, the one package-private implementation of `Model` over LangChain4j's `ChatModel` ([Library and adapter shape](05-library-and-adapter-shape.md), [ADR 0002](../../../docs/adr/0002-langchain4j-for-the-model-backend.md)), for `ollama` and `openai-compatible` through `OpenAiChatModel`:

- Prompts: the eight files of [assets/prompts](../assets/prompts/) move as they are into `model`'s resources, rendered by `PromptTemplate`; variables, the Card in tags, Follow-ups as user and assistant turns, as [Prompts per AI action](10-prompts-per-ai-action.md) settles.
- Per request: `maxOutputTokens` per AI action (Condense 512, Mnemonic 256, Follow-up 1,024, Translate 4,096), constants in code; `temperature`, `top_p`, `top_k` never set. Ollama always sends `reasoningEffort("none")`; OpenAI-compatible never does.
- Per `ChatModel`: the Provider's address (or its default), the name, `model.timeout`, `maxRetries(0)`; Ollama's key is `null`. A cut reply (`finishReason` LENGTH) with text ends with a last paragraph `…`.
- Failures for now: anything from LangChain4j becomes a `ModelException` with its message (the reason and the panel's second line come in [Failures and Cancel](18-failures-and-cancel.md)). `ProviderModel` is the only class that catches `RuntimeException` (the Checkstyle suppression is in place).
- ArchUnit: the only classes depending on `dev.langchain4j..` are `ProviderModel` and the per-Provider `ChatModel` factory.
- Voice answer: in a normal Session with a real Provider, `5` or its button shows a toast "not implemented yet" (both languages); the Demo session and `mock` keep the simulated flow.

## Done when

- `model` tests against a fake server on `com.sun.net.httpserver` with recorded replies (offline): each AI action sends its rendered system and user text, its `max_tokens`, and for Ollama `reasoning_effort: "none"`; a Follow-up sends the earlier turns; a LENGTH reply ends in `…`; a 500 is one request (no retry) and a `ModelException`.
- A ViewModel test: the Voice answer toast with a real Provider, the simulated flow in the Demo session.
- Hand check by the human: a normal Session against a live Ollama with `qwen3.5:9b` ([Live Models to try against](09-live-models-to-try-against.md)) gets Condense, Mnemonic, Translate and a Follow-up.
- `CLAUDE.md` "Done" holds.
