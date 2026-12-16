Type: prototype
Status: ready-for-human
Blocked by: 10

# Prompts against Claude

## Question

Do the prompts settled in [Prompts per AI action](10-prompts-per-ai-action.md) on the local Model ([the templates](../assets/prompts/); its harness on the local branch `prototype/prompts` takes a Provider with small changes) hold on Claude, and what changes for the Anthropic Provider? Try them on the same demo Cards through the Messages API and settle:

- which Claude Model is the one to try (and suggest as the Settings default text, if any);
- whether a template needs a change for Claude, given that every Provider shares one template per AI action;
- the reply length limit per AI action on Anthropic, where `max_tokens` also holds the thinking;
- what a typical call costs, as a fact for the human (no cost tracking in the app).

First, the human gets an API key ([Live Models to try against](09-live-models-to-try-against.md) has the facts): from the monthly API credits of a Max, Ultra or Team plan, or bought Console credits, and sets it in `FLASHCARDS_ANTHROPIC_API_KEY`. Not a claude.ai plan's sign-in. Links the sample replies as assets.
