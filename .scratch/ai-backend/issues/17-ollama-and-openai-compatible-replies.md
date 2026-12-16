Type: task
Status: resolved
Session: 38795d30-46b1-4797-928d-700e4a1331f4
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

## Answer

Built by AFK (2026-12-16).

- **`ProviderModel`** (package-private, `dev.projectf.model`) implements `Model` over a LangChain4j `ChatModel`. Each AI action renders `prompts/<action>.system.txt` and `prompts/<action>.user.txt` from `model`'s resources (`dev/projectf/model/prompts/`) with `PromptTemplate`, strips the result, and sends one `ChatRequest` with `maxOutputTokens` 512 / 256 / 1,024 / 4,096 (Condense, Mnemonic, Follow-up, Translate), constants in the class; no sampling parameter is set. Translate's `language` is the target's English display name (`Polish`, `English`); `category` is the Category path joined with ` > `. A Follow-up sends the Card in the system prompt, each earlier Follow-up as a user turn (rendered by `follow-up.user.txt`) and an assistant turn, and the new question last. A `LENGTH` reply gets `\n\n…` appended. Any `RuntimeException` from LangChain4j becomes `ModelException(message)`; a reply with no text is a `ModelException` too. `evaluateVoiceAnswer` throws a `ModelException`; the AI panel never calls it for a real Provider.
- **`ChatModels`** (package-private) is the per-Provider factory: `ollama(config)` and `openAiCompatible(config)` build `OpenAiChatModel` with the address (or `Provider.defaultEndpoint()` when blank), the name, `model.timeout` and `maxRetries(0)`, no API key (`null`, so no `Authorization` header); only `ollama` adds `reasoningEffort("none")`. [Anthropic and its API key](19-anthropic-and-its-api-key.md) adds `anthropic` here and the OpenAI-compatible key.
- **`Models.of`**: `OLLAMA` and `OPENAI_COMPATIBLE` give a `ProviderModel`; `ANTHROPIC` still `Model.none()`.
- **Wire facts a later ticket can rely on** (seen in `ProviderModelTest`): LangChain4j 1.25 maps `maxOutputTokens` to `max_tokens`; a builder-level `reasoningEffort` survives a per-request `maxOutputTokens`; the request body is pretty-printed JSON (`"max_tokens" : 512`); a 500 is one request with `maxRetries(0)`, and the exception message holds the server's error text.
- **Prompts** were copied, not moved: `assets/prompts` stays, so the links from [Prompts per AI action](10-prompts-per-ai-action.md) and the map keep working. The resources are the source from now on.
- **Fence**: `FenceRulesTest.ONLY_THE_PROVIDER_MODEL_REACHES_LANGCHAIN4J` lets only `dev.projectf.model.ProviderModel` and `dev.projectf.model.ChatModels` (and their nested classes) depend on `dev.langchain4j..`.
- **Voice answer**: `Model` gained `default boolean evaluatesVoiceAnswers()` (true; `ProviderModel` returns false). With such a Model, `5` or the Voice answer button shows the AI panel's toast "Voice answer is not implemented yet." / "Odpowiedź głosowa nie jest jeszcze gotowa." (`ai.voiceAnswer.notImplemented`) in place of recording; it closes on its dismiss button or when the Card changes. The Demo session and `mock` still record.
- **Not done here**: the hand check against a live Ollama with `qwen3.5:9b` (Condense, Mnemonic, Translate and a Follow-up in a normal Session) is the human's.

Next: the human's hand check above. `ChatModel` timeouts: `OpenAiChatModel.timeout` sets both the connect and the read timeout of LangChain4j's HTTP client, so `model.timeout` currently bounds each read, not only the wait for headers as [Failures, timeouts and cancel](08-failures-timeouts-and-cancel.md) put it; [Failures and Cancel](18-failures-and-cancel.md) should check this. The Polish toast says "not ready yet" ("nie jest jeszcze gotowa") over a literal "not implemented"; the human may want other wording.
