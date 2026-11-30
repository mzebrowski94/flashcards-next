Type: task
Status: ready-for-agent
Blocked by: 01, 08

# Render Markdown in card answers

## Question

Answers in real Decks are mostly lists and bold text; as plain text they show `**` and `\-`. Render them with commonmark-java into JavaFX text nodes, styled by the tokens.

- Supported: paragraphs, bold, italic, inline code, fenced and indented code blocks (monospace on a surface background), bullet and ordered lists (nested), hard line breaks (two trailing spaces), backslash escapes.
- Anything else renders as its plain text, never as an error.
- The mapping from the Markdown tree to styled runs is testable without a stage.

## Done when

- Tests over a fixture shaped like the human's samples (a bold term, a bullet list, a line starting with `\-`, inline code) show the expected styled runs.
- `CLAUDE.md` "Done" holds.
