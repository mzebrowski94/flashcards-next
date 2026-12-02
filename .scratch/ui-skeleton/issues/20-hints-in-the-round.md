Type: task
Status: resolved
Session: 03631a46-5058-4ea1-b25a-3eec03ec23b7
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

## Answer

- `RoundViewModel.start(rounds, hints, hintWords)`; `SessionSetupViewModel.start` passes the started `Session`'s `hints()` and `hintWords()`, and "Again" / "New quiz" keep them. With Hints on, a press goes question → Hint (`revealed()` and `hintShown()` both true) → whole answer (`hintShown()` false) → next Card; with Hints off `hintShown()` stays false. `←` shows the previous Card whole. `nextText` reads "Show hint" / "Pokaż podpowiedź" before the Hint, "Show answer" in it, "Finish" only on the whole last answer; `answerHint` reads "Press to show the hint" with Hints on. `hintWords()` is observable for the View.
- `ui.shell` `AnswerBlock.hint(words)` returns `Hint(shown, hidden)`: the spans up to the whitespace after the *N*-th whitespace-separated word, then the rest, a span cut in two keeping its style. `AnswerText(markdown, scale, shownWords, selection)` lays out both and gives hidden spans the style class `answer-hidden` (`-fx-opacity: 0`); `AnswerText.WHOLE` shows every block whole. Selection gets `PlainText` of the shown spans only, and the shown spans come first in each `TextFlow`, so a drag stops at the last shown word and `Ctrl+C` never copies a hidden one. List markers are separate labels and always show.
- `RoundView` rebuilds the `AnswerText` when `hintShown` changes; the laid-out text is the same, so the answer card keeps its size.
- The shortcut overlay's Round advance row reads "Show the hint or the answer, then the next card". `GLOSSARY.md` Hint now names code blocks too.

Next: not seen on screen (AFK); worth a look that the whole answer appears in place without a flicker or a scroll jump when the Hint step ends, since the `AnswerText` is rebuilt rather than its hidden spans faded in. A Hint step also runs for a Card whose every block is *N* words or fewer, where it looks like the whole answer; skipping it there is a product choice.
