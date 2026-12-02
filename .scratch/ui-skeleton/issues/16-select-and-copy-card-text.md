Type: task
Status: resolved
Session: 73f704cd-4c8e-4b11-8a5f-58a862ce23a5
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

## Answer

- **Model, without a stage**: `ui.shell` `PlainText` holds the rendered text of the question (`PlainText.of(String)`) or of the answer (`PlainText.of(AnswerMarkdown.blocks(...))`) as one run of offsets: each block's spans, then one offset between blocks. `copy(from, to)` (either order) gives each touched block on its own line, with its list marker (two spaces of indent per extra depth, then marker and a space) when the range starts at or before the block; Markdown marks and backslash escapes are already gone, since the spans hold the rendered text. `word(offset)` gives a word's range for a double-click, empty on spaces and punctuation. `PlainTextTest` covers both.
- **View**: `SelectableFlow` wraps each block's `TextFlow` in a `StackPane` with an unmanaged `Path` (`.text-selection`, `-color-accent-subtle`) behind the text, filled from `TextFlow.getRangeShape(start, end, true)` and redrawn in `layoutChildren()`, so it follows wrapping on resize. `TextSelection` is the Round's one selection: `attach(area, text, flows)` maps a mouse press or drag to an offset (`TextFlow.getHitInfo`; above a block gives its start, below the last gives the end), so a drag spans paragraphs, list rows and code blocks; a press in another area clears the old one. `copyWithShortcut(root)` puts the selection on the system clipboard on `Shortcut+C` while the focus is inside the Round (a mouse press in the answer moves it into the scroll pane).
- **Round**: the question is now a `Text` in a `SelectableFlow` (`#round-question`, 24px times the Zoom, weight 600), rebuilt when the Card or the Zoom changes, as the answer already was; each rebuild clears the selection. `Space`, `Enter` and the arrows are untouched: they run through `App`'s scene filter, and the selection takes no focus or keys besides `Ctrl+C`.
- `TextFlow.hitTest` and `rangeShape`, named in the ticket, are deprecated in JavaFX 27 (the build has `-Werror`); `getHitInfo` and `getRangeShape` replace them. No new dependency.
- `UiRulesTest.VIEWS_DO_NOT_LISTEN` forbids `subscribe` in Views, so the View reacts through bindings that rebuild nodes and through `layoutChildren()`, not listeners.
- **Tests**: `PlainTextTest` (stage-free copy and word ranges); `AppTest.draggingOverTheAnswerAndCtrlCCopiesItsPlainText` drags from the first to the last answer row, presses `Ctrl+C` and reads `An ordered collection:\n• by index\n• with duplicates` from the clipboard, with the three answer shapes drawn. Its fixture `Java/Collections.md` now has a three-block answer. Headless, `MOUSE_DRAGGED` reports no button down, so `TextSelection` remembers the primary press until release (row in `docs/workflow.md`).

Next: the screen was not seen (AFK). The human should check the highlight in both colour modes: `-color-accent-subtle` is `#eef2ff` in light mode, faint on a white card and on a code block's `-color-bg-subtle`, so `-color-accent-muted` with more contrast may read better. Open points: `Ctrl+C` is not listed in the shortcut overlay, since the selection lives in the View and the overlay lists `Shortcut`s declared by ViewModels; it does nothing while the focus sits in the top bar (after clicking a zoom button, before clicking the text); a selection does not scroll the answer when dragged past its edge; Shift+click does not extend a selection; when "Again" starts a Round whose first Card has the same question and answer as the shown one, no rebuild happens and the old selection stays.
