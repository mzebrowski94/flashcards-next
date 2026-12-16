Type: task
Status: resolved

# Live Models to try against

## Question

Live Models must exist before the prompts can be tried. A checklist for the human:

- Install Ollama and pull one small Model that fits the machine (for example a 3-8 B instruct Model); note its name and whether it runs on the GPU.
- Have an Anthropic API key with a little credit, kept in an environment variable, never in the repo. The app will read `FLASHCARDS_ANTHROPIC_API_KEY` ([Where the key lives](07-where-the-key-lives.md)).
- Optional: an OpenAI-compatible server (LM Studio, or Ollama's `/v1`) to check the generic Provider.

The answer records the Model names, the hardware, and where the key is, so [Prompts per AI action](10-prompts-per-ai-action.md) can run against them.

## Answer

Worked with the human (2026-12-16). The agent checked the local machine itself; the human decided to go local first and to try Claude in a separate ticket, [Prompts against Claude](12-prompts-against-claude.md).

- **Hardware.** NVIDIA GeForce RTX 5070 Ti, 16 GB VRAM. Ollama 0.40.22 runs on the default address `http://localhost:11434`.
- **The local Model for [Prompts per AI action](10-prompts-per-ai-action.md): `qwen3.5:9b`** (the human's pick): 9.0 B, Q4_K_M, 6.6 GB on disk, context up to 262,144, thinking and vision. Also installed: `nemotron-3.5-bolt:e4b` (7.5 B, thinking), `qwen2.5-coder:latest` (7.6 B), `qwen2.5-coder:14b`, `sonct988/gemma4-26b-a4b-it-q4km-256k:latest` (25.2 B MoE, 16 GB).
- **GPU.** Ollama loads `qwen3.5:9b` with its full 262,144 context: 15 GB, split 9 % CPU / 91 % GPU. The first call took 57 s, mostly loading; once loaded, a short Translation with thinking off answered in 0.8 s. A smaller context would keep it all on the GPU, but that is Ollama's server setting (`OLLAMA_CONTEXT_LENGTH`), not the app's: `/v1` cannot set `num_ctx` per request ([Provider APIs](02-provider-apis.md)).
- **Thinking is on by default over `/v1`.** `/v1/chat/completions` with `max_tokens: 200` returned `content: ""`, the 200 tokens spent in `reasoning`, and `finish_reason: "length"`. `reasoning_effort: "none"` turns it off ("Das Herz pumpt Blut.", 7 tokens, 0.8 s); `think: false` is ignored on `/v1`. LangChain4j 1.25.0 sends it through `OpenAiChatModel.builder().reasoningEffort(String)` (checked with `javap`). Without it, every thinking Model on Ollama hits the empty-reply case of [Failures, timeouts and cancel](08-failures-timeouts-and-cancel.md) at a short length limit. Carried into [Prompts per AI action](10-prompts-per-ai-action.md).
- **OpenAI-compatible.** Ollama's own `/v1` serves as the generic Provider's test server: `/v1/models` lists all five Models. No LM Studio.
- **Anthropic: no key yet.** The Claude API is billed apart from a claude.ai plan. Max, Ultra and Team plans include monthly API credits (100, 200, up to 500 USD) claimed by linking a Claude Console organization on claude.ai under Settings → Billing → API credits; Pro has none, so credits are bought in the Console. A plan's sign-in (the OAuth token Claude Code uses) may not be used by the app ([API credits for subscribers](https://platform.claude.com/docs/en/about-claude/api-credits-for-subscribers)). When a key exists it goes in `FLASHCARDS_ANTHROPIC_API_KEY`, never in the repo.
