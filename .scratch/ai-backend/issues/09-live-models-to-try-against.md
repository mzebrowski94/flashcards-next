Type: task
Status: ready-for-human

# Live Models to try against

## Question

Live Models must exist before the prompts can be tried. A checklist for the human:

- Install Ollama and pull one small Model that fits the machine (for example a 3-8 B instruct Model); note its name and whether it runs on the GPU.
- Have an Anthropic API key with a little credit, kept in an environment variable, never in the repo. The app will read `FLASHCARDS_ANTHROPIC_API_KEY` ([Where the key lives](07-where-the-key-lives.md)).
- Optional: an OpenAI-compatible server (LM Studio, or Ollama's `/v1`) to check the generic Provider.

The answer records the Model names, the hardware, and where the key is, so [Prompts per AI action](10-prompts-per-ai-action.md) can run against them.
