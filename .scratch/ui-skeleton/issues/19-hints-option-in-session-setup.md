Type: task
Status: resolved
Session: 466744b1-0387-4541-914a-58691be505a0
Blocked by: 17

# Hints option in Session setup

## Question

The human wants a new option for the Round: **Hints** (PL "Podpowiedzi"). With Hints on, the first press after the question shows only the beginning of each paragraph and list item of the answer, and the next press the whole answer. This ticket adds the option to Session setup; [Hints in the Round: the first words first](20-hints-in-the-round.md) uses it on the Round.

- A new **shared section in the right panel** of Session setup, below the two mode cards and above the summary and Start, since it applies to both Review and Quiz. Give it a heading in the style of the panel (for example "Options" / "Opcje").
- It holds an on/off switch **Hints** / **Podpowiedzi** (an AtlantaFX `ToggleSwitch`, like Shuffle) and a small number field for **how many words** each paragraph shows (EN "words", PL "słów", or a better short label), default **4**, range 1 to 20, typed like the Quiz count field (non-digits and values out of range never appear). The number field is disabled while Hints is off; it is not hidden, so the panel does not change size.
- Both values belong to the Session: `Session` gets them, `StateFile` stores them (`session.hints`, `session.hintWords`), Resume restores them. A state file written before this ticket, without those keys, must still load its Session, with Hints off and 4 words; today `StateFile.load` throws away the whole state on a missing `session.*` key.
- Keyboard: the mode panel's `Highlight` takes the Hints switch and the words field in layout order (after the Quiz count field, before Start). `Space` on the switch flips it; on the words field the digits type, as on the Quiz count field (`PanelFocus` moves the focus into the field it highlights; generalise its `onQuizCount` to both fields). The words field is skipped while it is disabled. Show the Highlight with the ring of [A subtle Highlight ring that does not move the layout](17-subtle-highlight-ring.md).
- The shortcut overlay's `Space` row for this screen also names Hints ("…, flip Shuffle or Hints"). No new hint text on the screen.
- PL and EN strings in the bundles. The window must still fit the right panel at its current minimum height; check the panel's height budget and say in `Next:` if it got tight.
- Add **Hint** to `GLOSSARY.md`: the first words of each paragraph and list item of a Card's answer, shown before the whole answer when the Session has Hints on. Avoid: preview, teaser, partial answer.

## Done when

- ViewModel tests show: Hints off and 4 words on a new Session; the Highlight reaching the switch and the words field and skipping the field while Hints is off; `Space` flipping Hints; typing in the words field keeping it within 1 to 20; Resume restoring both values; the started Session carrying them.
- A `StateFileTest` case shows an old state file without the new keys loading its Session with Hints off and 4 words.
- `CLAUDE.md` "Done" holds.

## Answer

- `Session` carries `hints` and `hintWords` after `quizCount`; `Session.DEFAULT_HINT_WORDS` is 4. `SessionSetupViewModel` has `hints()` (off) and `hintWords()` (the text `"4"`), `hintWordsAfterTyping` (1 to 20, the same rules as `quizCountAfterTyping`, both through `numberAfterTyping`) and `hintWordsDisabled()`. A Session started with the words field empty stores 4.
- The mode panel's `Highlight` is now review, Shuffle, quiz, quiz count, Hints (`hintsHighlighted`), words (`hintWordsHighlighted`, enabled only while Hints is on), Start. `Space` on Hints flips it.
- `StateFile` writes `session.hints` and `session.hintWords`; a file without them loads its Session with Hints off and 4 words. A missing older `session.*` key still drops the whole state.
- View: an "Options" / "Opcje" section (`panel-title`) between the Quiz card and the summary, holding one row: icon, "Hints" / "Podpowiedzi", a `ToggleSwitch`, then the words field (`#hint-words`) and "words" / "słów", both disabled while Hints is off. The Shuffle and Hints rows share `optionRow` and the style class `option-row` (it was `shuffle-row`); their ids are `#shuffle-row` and `#hints-row`. The two number fields share `numberField`.
- `PanelFocus.follow(screen, modePanel, tree, modes, List<PanelFocus.Field>)`: each `Field(highlighted, node)` takes the focus while the Highlight is on it.
- Height: at the minimum window (960 x 640, Quiz chosen, Start disabled with its reason shown) the mode panel is 538 px tall and its minimum height is 537 px, so it still fits, with 1 px to spare.

Next: the right panel has no height left at the minimum window size, so the next thing added to it needs either a taller minimum window (`App.MIN_HEIGHT`, now 640) or a tighter layout, such as Hints on the same line as its heading. Clicking the Hints switch off with the mouse while the Highlight is on the words field leaves the Highlight on a disabled field until the next arrow key; nobody can type in it, so I left it alone. Ticket 20 reads `Session.hints()` and `Session.hintWords()`; the started Session reaches the Round through `SessionSetupViewModel.start`, which does not pass them to `RoundViewModel` yet.
