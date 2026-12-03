Type: task
Status: resolved
Session: 035170f1-7df2-4137-9583-1700333a51b6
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

## Answer

The chat is built end to end against the Model port's `followUp`.

- **`AiPanelViewModel`** keeps, per Card with the other AI results, the Follow-ups (question, reply once it arrived, or the Model's message once it failed) and whether `1` opened the chat. `chatShown()` holds with the whole answer shown and the chat opened or a Follow-up on the Card; `followUps()` lists them as `FollowUpRow` (a public record in `viewmodel`, because Views cannot reach `core`'s `FollowUp`); `draft()` is the field's text, bound both ways, cleared on sending.
- **`1` / Ask** opens the chat and sets `chatFocused()`. It needs only a connected Model and the whole answer: the Ask button stays enabled while a Follow-up is pending. Sending (`Enter` in the field, or the send button) is what one pending Follow-up per Card disables (`sendDisabled()`), as is the retry (`retryFollowUpDisabled()`).
- **Earlier Follow-ups** sent to the Model are the ones before the asked one that got a reply; a failed one is left out, and `retryFollowUp(index)` asks it again with the Follow-ups before it. A failed Follow-up shows `ai.ask.failed` with the Model's message as tooltip and a Retry on its own bubble; the panel's error line is not used for Ask.
- **Glide**: `landings(AiAction.ASK)` counts `1` presses and replies landing on the shown Card; `RoundView` glides to the chat on each.
- **Keys while typing**: `chatFocused()` is the ViewModel's view of the field's focus; `ChatFocus` (View) requests the focus when it turns on and gives it back to the Round when it turns off, and reports the field's own focus changes back through `focusChat(boolean)`. While it holds, the Round's `Space`/`Enter`/`Right` and `Left` Shortcuts are inactive (so the field gets the caret keys), `Enter` sends (a new Shortcut, "Send the Follow-up", listed in the overlay), and `Esc` leaves the field; the next `Esc` asks to end the Round. Digits and `Space` already type, as for every text field.
- **`App`**: the `KEY_TYPED` of a keystroke whose `KEY_PRESSED` the shell handled is consumed now. Without it, `1` moved the focus into the field and its own `KEY_TYPED` typed "1" there (found by the TestFX test; a row in `docs/workflow.md`).
- **View**: the chat card under the Mnemonic, in the scroll area, drawn as ticket 02 recorded (`.chat-card`, `.chat-bubble.user` / `.model`, `.ai-field`, `.ai-send`); replies are `AnswerText` at 15/17 of the Zoom scale, so they are selectable and Zoom applies; a pending reply is a "…" bubble.
- `GLOSSARY.md` gets **Chat**; [backend-handoff.md](../backend-handoff.md) says which earlier Follow-ups reach the port.
- Tests: `AiPanelViewModelTest` (`1` opening the chat, focused, glided to; question at once then reply; earlier Follow-ups passed; empty input ignored; sending disabled while pending; the chat kept per Card across `←` and "Again"; the error and the retry; digits, `Space` and arrows reaching the field and `Esc` leaving it before ending the Round), the overlay rows in `RoundViewModelTest`, and the headless `AppTest` on the Demo session: `1` focuses the field, `2 3` types, `Esc` leaves it, a second `Esc` asks to end the Round.

Next: the hand test should look at the chat in both colour modes and at 960 × 640 with a few Follow-ups, at the glide on `1` and on a reply, and at the error bubble (`MockModel` fails on "fail"). The draft in the field is one for the Round, not one per Card; whether it should be kept per Card is a product question. The chat has no height limit, as the map's "Not yet specified" already says.
