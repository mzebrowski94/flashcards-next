Type: task
Status: resolved
Session: 647f2bf7-6584-47f4-b55e-358e43a64627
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

## Answer

The Round answer is rendered from Markdown in `ui.shell`, all package-private:

- `AnswerMarkdown.blocks(markdown)` parses with commonmark-java and returns a flat `List<AnswerBlock>`: each block is `TEXT` or `CODE`, has a list `depth` (0 outside lists), a `marker` (`•`, `3.`, `1)`, or `""` for a continuation paragraph) and `Span`s (`text`, `bold`, `italic`, `code`). Adjacent spans of one style merge; a hard line break is a `\n` inside a span, a soft one a space. An item whose first child is a nested list gets an empty block carrying its marker.
- Fallback: headings and block quotes keep their inline text, links and images their text and alt text, HTML blocks and inline HTML their literal source, thematic breaks and link reference definitions show nothing.
- `AnswerText` (a `VBox`) turns the blocks into `TextFlow`s of `Text` nodes with the style classes `answer-span`, `answer-bold`, `answer-italic`, `answer-code`; code blocks sit in `answer-code-block` (monospace on `-color-bg-subtle`); list rows indent 24 px per level with an `answer-marker` label.
- `RoundView` binds a `BorderPane`'s center to a new `AnswerText` per answer (`Bindings.createObjectBinding`), since Views may not add listeners. The `#round-answer` id is now on that `BorderPane`, no longer on a `Label`.
- `AnswerMarkdownTest` covers a fixture shaped like the human's samples (`ui/src/test/resources/dev/projectf/ui/shell/sample-answer.md`), nested emphasis, both code block kinds, ordered and nested lists, and the fallback.

The styled pieces are called spans, not "runs", because the glossary avoids "run" as a synonym for Session and Round.

Next: inline code is monospace in the accent colour with no background, because a `Text` cannot carry one; a `Label` per code span would give it a surface but would not wrap inside the span. Nobody has seen the rendering yet (AFK), so the human should check font sizes, list indent and the code block colours in both modes.


## Comments

- 2026-12-01, human: inline code in the accent colour without a background is fine for now; font sizes, list indent and code-block colours are fine in both colour modes. Larger or smaller text comes through the zoom in [13](13-round-finish-and-zoom.md).
