Type: prototype
Status: resolved
Blocked by: 09

# Prompts per AI action

## Question

What does each AI action send? Draft a system prompt and a user prompt template for Condense, Translate, Mnemonic and Follow-up (with earlier Follow-ups as chat history), try them on the demo Cards against `qwen3.5:9b` on Ollama from [Live Models to try against](09-live-models-to-try-against.md), and settle (Claude follows in [Prompts against Claude](12-prompts-against-claude.md)):

- the template format and the variables (question, Markdown answer, Deck, Category path, target language, earlier Follow-ups);
- the reply language (the language of the Card's answer, except a Translation);
- the Markdown the reply may use (what `AnswerText` renders, nothing richer);
- the reply length limit per AI action (on Anthropic, `max_tokens` also holds the thinking, which some Models cannot turn off; see [Provider APIs](02-provider-apis.md));
- whether the Deck and Category path help or distract;
- thinking: whether the Ollama adapter always sends `reasoning_effort: "none"` (LangChain4j `reasoningEffort`), since a thinking Model over `/v1` otherwise spends a short length limit on reasoning and returns no text, and whether any AI action gains from thinking.

Links the prompts and sample replies as assets.

## Answer

Prototyped with the human (2026-12-16): every proposal accepted, with the human's change to the reply language of a Follow-up. Assets: the final templates in [assets/prompts](../assets/prompts/) (the eight files the `model` module takes over as they are); the harness and every sample reply on the local branch `prototype/prompts` (commit `cd61ac5`, never merged), in `.scratch/ai-backend/prototype-prompts/samples/`, `baseline.md` first. Samples written before `fixed-qwen.md` and `fixed-gemma.md` sent the Follow-up question in place of the Card's question in the Follow-up system prompt (a harness bug, fixed by the variable `{{followUp}}`).

- **Format.** Two files per AI action, `<action>.system.txt` and `<action>.user.txt` (`condense`, `translate`, `mnemonic`, `follow-up`), rendered by LangChain4j's `PromptTemplate` (`{{name}}`). Variables: `question`, `answer`, `deck`, `category` (the Category path joined with ` > `), `language` (Translate: the target's English name, `Polish` or `English`), `followUp` (the new Follow-up question). The Card goes in `<deck>`, `<category>`, `<question>` and `<answer>` tags. A Follow-up puts the Card in the system prompt, the earlier Follow-ups as user and assistant turns (each user turn rendered by `follow-up.user.txt`), and the new question as the last user turn. One template per AI action serves every Provider; [Prompts against Claude](12-prompts-against-claude.md) checks it on Claude.
- **Reply language.** Condense and Mnemonic: the language of the Card's answer (the Polish Card got Polish replies). Translate: the target language; an answer already in it comes back unchanged (gemma) or lightly reworded (qwen). **Follow-up: the language of its question**, over the language of the Card's answer settled while charting (the human's change). It needs the rule in the system prompt and `(Reply in the language of this question.)` after the question; with both, every Follow-up on qwen and gemma replied in its question's language, an English question on a Polish Card included.
- **Markdown.** Only what `AnswerText` renders: paragraphs, bullet and numbered lists, bold, italic, inline code, fenced code blocks; no headings, tables, links, quotes, HTML or LaTeX. Both Models wrote LaTeX (`$O(n)$`) until it was forbidden by name, and a Mnemonic came as a list until "a single paragraph: no list" was added. Translate keeps the answer's own Markdown.
- **Reply length limit per AI action** (`max_tokens`, in code): Condense 512, Mnemonic 256, Follow-up 1,024, Translate 4,096. Longest replies seen on qwen: 175, 86, 481 and 356 tokens; Translate is generous because a cut Translation is useless and the user's answers can be long. Anthropic, where `max_tokens` also holds the thinking, is [Prompts against Claude](12-prompts-against-claude.md)'s.
- **Deck and Category stay.** Without them the demo Cards' replies did not change visibly; they cost about 17 tokens and disambiguate a short question.
- **Thinking off.** The Ollama adapter always sends `reasoning_effort: "none"` (`OpenAiChatModel.builder().reasoningEffort("none")`); the OpenAI-compatible Provider does not send it, since a generic server may reject it. With thinking on, 7 of 9 calls spent 2,048 tokens in about 35 s and returned no text, and the one finished Follow-up was wrong. No AI action gains from it.
- **Facts about the local Models (not decisions).** With thinking off, `qwen3.5:9b` answers in 0.4-8 s, but its Polish is poor ("Wyznaczniki" for checked exceptions, a Cyrillic word, typos) and its Follow-ups invent facts (a JVM flag `-XX:+UseIntegerCache`, "arrays have no `equals()`"). `gemma4` 26B (MoE, about 4 B active) translates into clean Polish at the same speed once loaded (the first call 85 s), and errs less, though it still made up a reason for the `Integer` cache range. The prompts are not the limit; the Model is.
