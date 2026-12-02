Type: task
Status: ready-for-agent
Blocked by: 19

# Hints in the Round: the first words first

## Question

With Hints on in the Session ([Hints option in Session setup](19-hints-option-in-session-setup.md)), the Round reveals each answer in two steps.

- **Steps.** `Space`, `Enter` or `→` (and the Next button): question → **Hint** → whole answer → next Card. With Hints off nothing changes. `←` shows the previous Card with its whole answer, as now. "Finish" on the last Card ([Round screen: "Finish" on the last Card, zoom for question and answer](13-round-finish-and-zoom.md)) appears only once the whole answer shows. The Next button's text and the hint under the question say what the next press does (for example "Show hint" / "Pokaż podpowiedź" before the Hint, "Show answer" after it).
- **What the Hint shows.** Every block of the answer shows its first *N* words, *N* being the Session's word count (default 4): each paragraph, each list item at every depth, each code block. A block of *N* words or fewer shows whole. List markers always show. The shown words keep their Markdown styling (bold, italic, inline code). Words are split on whitespace; punctuation stays with its word.
- **No jump.** The human chose this over an ellipsis: the whole answer is laid out in the Hint step, and the words after the first *N* of each block are drawn invisible, so the whole answer appears without anything moving. The answer card has its final size from the Hint step on. Zoom and both colour modes work in both steps.
- **Selection.** In the Hint step, a drag and `Ctrl+C` ([Select and copy the question and the answer](16-select-and-copy-card-text.md)) never copy an invisible word.
- The split into shown and hidden words belongs to the answer's blocks in `ui.shell` (`AnswerMarkdown` / `AnswerBlock` / `AnswerText`), next to the rendering it changes. The ViewModel only knows the step and the word count.

## Done when

- ViewModel tests show the three steps with Hints on (what the Next text says at each, when the answer is shown whole, "Finish" only after the whole last answer), `←` showing the whole answer, and Hints off behaving as before.
- Tests without a stage show the split of a sample answer: a paragraph, a nested list, a code block, a block shorter than *N*, styled words across the cut.
- `CLAUDE.md` "Done" holds.
