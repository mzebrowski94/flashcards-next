Type: task
Status: resolved
Session: 67ce2e50-1660-4b4c-aa65-4cd40ddc5625
Blocked by: 05

# Condense: the Condensed answer in a tab

## Question

`4` (and the Condense button) asks the Model for a Condensed answer of the shown Card, as [AI panel on the Round, with the Mnemonic](05-ai-panel-in-the-round.md) does for the Mnemonic.

- Tabs above the answer card, drawn as [AI panel look and feel](02-ai-panel-prototype.md) recorded: "Answer" and "Condensed". With no Condensed answer yet there is no tab bar. The "Condensed" tab appears when the reply arrives and opens by itself if the Card is still shown, with the Round scrolled back to the top.
- The Condensed answer is Markdown, rendered like the answer (`AnswerText`), with Zoom, both colour modes and Text selection with `Ctrl+C`.
- The chosen tab is kept per Card for the app run, with the AI results; a Card shown again opens on the tab it was left on.
- Hints apply to the original answer only; the Condensed tab is reachable only once the whole answer shows.
- A second Condense when one exists switches to its tab instead of asking again.
- The tab mechanism is built so the Translation tab of [Translate: the answer in the other language](07-translation-tab.md) is one more tab, not a second mechanism.
- `GLOSSARY.md` gets **Condensed answer**.

## Done when

- ViewModel tests: no tabs before Condense; the tab appearing and opening on arrival; staying on "Answer" when the reply lands while another Card is shown; the tab kept per Card across `←` and "Again"; a second Condense switching tabs without a request.
- `CLAUDE.md` "Done" holds.

## Answer

`4` and the Condense button ask `Model.condense` for the shown Card; the reply is drawn in the answer card under a "Condensed" / "Skrót" tab.

- **`AnswerTab`** (`viewmodel`, public enum: `ANSWER`, `CONDENSED`) names each tab with its label key and the `AiAction` whose reply it draws (none for `ANSWER`). Ticket 07 adds `TRANSLATION("ai.tab.translation", AiAction.TRANSLATE)` and adds `TRANSLATE` to `AiPanelViewModel.BUILT` and to the `switch` in `ask`; the tab bar, the per-Card choice, the opening on arrival and the second-press switch then work for it unchanged.
- **`AiPanelViewModel`**: `tabs()` lists the tabs of the shown Card, empty (no tab bar) while the answer is the only one or before the whole answer shows; `selectedTab()` is the Card's kept tab, `ANSWER` before the whole answer; `tabReply()` is the selected tab's reply; `select(AnswerTab)` keeps the choice in the Card's AI results. A reply with a tab that lands on the shown Card with the whole answer showing opens its tab; landing elsewhere leaves its Card on the tab it had. `run` on an action whose reply exists selects its tab and asks nothing (the Mnemonic, with no tab, still does nothing).
- **Glide per AI action**: `landings()` became `landings(AiAction)`. `RoundView` glides to the Mnemonic card on Mnemonic landings and to the answer card (the top) on Condense landings.
- **View**: the tab bar (underline buttons, `.answer-tab-bar` / `.answer-tab`, the prototype's CSS) sits between the question card and the scroll area, gap 4, and stays put. The selected tab is marked with the `:highlighted` pseudo-class through `HighlightOutline.show`, because ArchUnit forbids a View to `subscribe`. The answer card draws `AnswerText` of the reply (whole, zoomed, selectable with `Ctrl+C`) when a tab other than "Answer" is selected; Hints apply only to the "Answer" tab.
- Tests in `AiPanelViewModelTest`: no tabs before Condense or in the Hint step, the tab opening on arrival and kept after "Again", staying on "Answer" when the reply lands on another Card, the tab kept per Card across `←`, a second Condense switching tabs without a request. No TestFX test; the tab bar was not seen running.

Next: the human's hand test should look at the tab bar in both colour modes and at 960 × 640, and at the glide to the top on arrival. There are no keys for the tabs; whether they need some (the map lists none) is a product question.
