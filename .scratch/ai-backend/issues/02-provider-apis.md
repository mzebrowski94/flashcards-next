Type: research
Status: resolved

# Provider APIs

## Question

The facts about each Provider's HTTP API that the adapters and the Settings screen depend on, current as of December 2026:

- **Ollama**: the native API (`/api/chat`, `/api/tags`) against its OpenAI-compatible endpoint (`/v1/chat/completions`, `/v1/models`). What the native API offers that the compatible one lacks (`keep_alive`, `think`, structured output with a JSON schema, options such as `num_ctx`), error replies when the server is down or the Model is not pulled, the default port.
- **Anthropic**: the Messages API (`/v1/messages`, required `max_tokens`, headers and API version), `/v1/models`, error types and status codes (overloaded, rate limit, auth), structured output.
- **OpenAI-compatible**: what servers that claim compatibility (OpenAI itself, LM Studio, llama.cpp server, vLLM, OpenRouter) differ on: `/v1/models`, auth header, error shape, structured output (`response_format`).

The answer should say whether one OpenAI-compatible adapter can serve Ollama without losing something the app needs.

## Answer

Findings on the local branch `research/provider-apis` (commit `e5af627`), file `.scratch/ai-backend/research/provider-apis.md`; read it with `git show research/provider-apis:.scratch/ai-backend/research/provider-apis.md`.

One OpenAI-compatible adapter can serve Ollama at `http://localhost:11434/v1` with no key: structured output, `reasoning_effort`, `/v1/models` and OpenAI-shaped errors are there; lost are `num_ctx` per request (the context window is the server's, 4k tokens by default below 24 GiB VRAM) and Model details in the list (both reachable through native `/api/tags` and `/api/show` if needed). Anthropic keeps its own Messages API: its OpenAI layer is not production-ready. Facts the adapters must respect: Anthropic API version `2026-10-21` rejects `temperature`, `top_p` and `top_k`; `max_tokens` is required and includes thinking, which is on by default and cannot be turned off on some Models; Ollama reads `max_tokens`, not `max_completion_tokens`; error bodies differ per server and OpenRouter can send an error in a 200; a 429 for a spend limit (`enforced_spend_limit_reached`) or a quota is not worth retrying, 529 and 429 with `retry-after` are; Ollama answers 404 for a Model not pulled and 503 for a full queue. Open: LM Studio's and llama.cpp's handling of `max_completion_tokens` and `reasoning_effort`, and what Ollama does with a prompt longer than its context window.
