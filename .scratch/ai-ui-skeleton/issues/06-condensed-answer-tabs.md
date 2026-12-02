Type: task
Status: ready-for-agent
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
