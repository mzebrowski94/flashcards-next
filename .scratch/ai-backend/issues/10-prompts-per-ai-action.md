Type: prototype
Status: ready-for-human
Blocked by: 09

# Prompts per AI action

## Question

What does each AI action send? Draft a system prompt and a user prompt template for Condense, Translate, Mnemonic and Follow-up (with earlier Follow-ups as chat history), try them on the demo Cards against the small local Model and Claude from [Live Models to try against](09-live-models-to-try-against.md), and settle:

- the template format and the variables (question, Markdown answer, Deck, Category path, target language, earlier Follow-ups);
- the reply language (the language of the Card's answer, except a Translation);
- the Markdown the reply may use (what `AnswerText` renders, nothing richer);
- the reply length limit per AI action (on Anthropic, `max_tokens` also holds the thinking, which some Models cannot turn off; see [Provider APIs](02-provider-apis.md));
- whether the Deck and Category path help or distract.

Links the prompts and sample replies as assets.
