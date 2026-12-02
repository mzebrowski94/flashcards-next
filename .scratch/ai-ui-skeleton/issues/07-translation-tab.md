Type: task
Status: ready-for-agent
Blocked by: 06

# Translate: the answer in the other language

## Question

`2` (and the Translate button) asks the Model for a Translation of the shown Card's answer, shown as a third tab, "Translation", next to "Answer" and "Condensed" ([Condense: the Condensed answer in a tab](06-condensed-answer-tabs.md)).

- **Target language**: Polish or English. It defaults to the language the app's UI is not in, and the user switches it on the Translate button as [AI panel look and feel](02-ai-panel-prototype.md) recorded. The button and the tab show the target's flag (the existing `Flags`). The chosen target is remembered in `state.properties` (state, not configuration).
- One Translation per Card and target language: switching the target and pressing `2` again asks for the other; the tab shows the Translation for the current target, and pressing `2` when it exists switches to the tab.
- Only the answer is translated, not the question. The Translation is Markdown, rendered and selectable like the answer.
- `GLOSSARY.md` gets **Translation**.

## Done when

- ViewModel tests: the default target for each UI language; switching the target; the Translation tab appearing with the target's language; a second target asking again while the first stays kept; the target surviving a restart (the `StateStore` round trip).
- [backend-handoff.md](../backend-handoff.md) notes how the target language reaches the port.
- `CLAUDE.md` "Done" holds.
