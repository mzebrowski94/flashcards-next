Type: task
Status: resolved
Session: 105c3c40-19e0-4ebe-85f7-48bf163d17c1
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

## Answer

`2` and the Translate button ask `Model.translate(card, target)` for the shown Card; the reply is drawn in the answer card under a "Translation" / "Tłumaczenie" tab, with the target's flag at 80 % right of the label.

- **Target language**: `AiPanelViewModel` keeps the chosen target, `null` until the user switches it, and then uses it; unset, the target is `Language.other()` of the UI language, so it follows `Ctrl+L`. `switchTranslationTarget()` (the flag chip on the Translate button, or `Shift+2`, listed in the overlay) flips it and remembers it through `ShellViewModel.rememberTranslationTarget` in `StoredState.translationTarget`, saved by `StateFile` as `translationTarget=POLISH|ENGLISH`. `translationIntoPolish()` now follows the target; `switchTargetText()` is the chip's tooltip ("Switch the language of the Translation (Shift+2)").
- **Replies per target**: a Card's AI results keep Translations by `Language` beside the other replies. Everything that asks "does this action have a reply" (the tab list, the tab's reply, "Done", a second press switching tabs) looks at the Translation of the current target, so switching the target hides the tab until that target's Translation exists, and switching back shows the kept one without asking. A request fixes its target when asked; a Translation that lands after the target was switched neither opens its tab nor counts as a landing.
- **Tab**: `AnswerTab.TRANSLATION` is the third constant; the tab mechanism of ticket 06 did the rest. Pending stays one per AI action per Card, so while one Translation is pending the other target cannot be asked.
- **View**: `Flags.polishOrEnglish(ObservableBooleanValue)` draws the target's flag for the chip and the tab. The chip consumes its mouse press, release and click, so a click on it switches the target and does not fire the Translate button; the chip has an accent border on hover. The answer card glides to the top on Condense and Translate landings through one summed landing count, because `Glide` keeps one glide per node.
- Tests: `AiPanelViewModelTest` (default target for each UI language, `Shift+2` switching without a request, the tab opening with the target's Translation, a second target asking again while the first stays kept, a late landing after a switch), `RememberedStateTest` (the target survives a restart), `StateFileTest` (the round trip). No TestFX test; the chip and the tab flag were not seen running.

Next: in the hand test, check that a click on the flag chip switches the language without translating, and the flag in the tab, in both colour modes. The chip is part of the Translate button, so it is disabled with it (disconnected, before the whole answer shows, while a Translation is pending); `Shift+2` works throughout. Whether the chip should stay usable then is a product question.
