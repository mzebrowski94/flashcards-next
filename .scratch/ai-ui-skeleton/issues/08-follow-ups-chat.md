Type: task
Status: ready-for-agent
Blocked by: 05

# Ask: Follow-ups in a chat under the answer

## Question

`1` (and the Ask button) opens a chat under the answer, drawn as [AI panel look and feel](02-ai-panel-prototype.md) recorded, where the user asks the Model about the shown Card.

- The chat's title is "Ask" / "Zapytaj".
- `1` shows the chat, glides the Round to it as ticket 02 recorded, and puts the focus in its text field. `Enter` in the field sends; an empty field sends nothing. While the field has focus, digits and `Space` type, as for every text field; `Esc` in the field leaves it (focus back to the Round), and only then does `Esc` ask to end the Round.
- Each Follow-up shows the question at once and the reply when it arrives, with the loading animation of the panel meanwhile; a reply landing on the shown Card glides the Round to it. The Model receives the earlier Follow-ups on that Card. One pending Follow-up per Card: sending is disabled until the reply or the error.
- The chat belongs to its Card, with the AI results: `←`, "Again" and coming back show it again. A Card with Follow-ups shows its chat without pressing `1`.
- Replies are Markdown, rendered and selectable like the answer; Zoom applies.
- A failed Follow-up shows the error on that Follow-up with a retry (`MockModel` fails on "fail").

## Done when

- ViewModel tests: `1` opening the chat; sending adding the question, then the reply; the earlier Follow-ups passed to the Model; empty input ignored; sending disabled while pending; the chat kept per Card across `←` and "Again"; the error and the retry; the shortcuts while typing (digits type, `Esc` leaves the field first).
- A headless TestFX test, if the focus wiring is the risk: `1` focuses the field, `Esc` leaves it.
- `CLAUDE.md` "Done" holds.
