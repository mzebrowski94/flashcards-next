Type: task
Status: ready-for-agent
Blocked by: 13

# Select and copy the question and the answer

## Question

The human wants to select part of a question or an answer and copy it, like ordinary text, for example to search for it on the web. Today both are `Label` / `Text` nodes that cannot be selected.

- A mouse drag selects text within the question, or within the answer (across its paragraphs, list rows and code blocks). Double-click selects a word. The selection is highlighted in the accent's subtle colour, readable in both colour modes.
- `Ctrl+C` copies the selection as plain text: the rendered text, without Markdown marks (`**`, backslash escapes), list rows on their own lines with their markers.
- The selection clears when the Card changes. `Space`, `Enter` and the arrows keep working while text is selected.
- Keep the Markdown rendering of [Render Markdown in card answers](11-markdown-answers.md) and the zoom of [Round screen: "Finish" on the last Card, zoom for question and answer](13-round-finish-and-zoom.md).
- No new dependency: the root `pom.xml` is guarded. `TextFlow.hitTest` and `TextFlow.rangeShape` (and `caretShape`) give the character under the mouse and the highlight shape. When that turns out not to be enough, block the ticket and propose the dependency (for example RichTextFX) with its trade-offs.

## Done when

- Tests without a stage show which plain text a selection range over the answer's blocks copies.
- A headless TestFX test shows a drag over the answer and `Ctrl+C` putting the expected text on the clipboard.
- `CLAUDE.md` "Done" holds.
