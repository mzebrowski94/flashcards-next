Type: task
Status: ready-for-agent
Blocked by: 09

# Cancel: stop the AI requests of the shown Card

## Question

`X` (and a cancel button next to the gear in the AI panel's bar) cancels what the AI is doing for the shown Card: every pending AI request of that Card and a running recording ([Voice answer: speak the answer and let the Model evaluate it](09-voice-answer.md)). It ends the waiting too: the panel's sweep, the gear, the button's recording sweep and every "Working…" stop at once.

- **Button.** A flat icon button (`Material2OutlinedAL.CLOSE` or `Material2OutlinedAL.CANCEL`, whichever reads better beside the gear) with a key badge `X`, placed right after the gear in the header ([AI panel look and feel](02-ai-panel-prototype.md)). Tooltip and accessible text "Cancel the AI requests (X)" / "Anuluj zapytania do AI (X)". Shown only while the shown Card has a pending request or a recording, like the gear. A click on it cancels and does not toggle the panel: it consumes its mouse press, release and click, as the flag chip on Translate does.
- **Key.** `X`, a `Shortcut` listed in the Shortcut overlay, active only while there is something to cancel. As for every plain key, it types in the chat field.
- **What it cancels.** Every pending request of the shown Card (Mnemonic, Condense, Translation, Follow-up, Voice answer evaluation) and a running recording, which is discarded without being sent. Requests on other Cards keep running. A cancelled action goes back to how it was before it was asked: its button usable again, no error line, no "Done". A cancelled Follow-up is removed from the chat, and its question goes back into the field when the field is empty. A cancelled evaluation leaves the Card's earlier evaluation, if any, in place.
- **A late reply.** A reply or a failure that arrives after its request was cancelled is dropped: it lands nowhere and counts as no landing.
- **Stopping the call.** The ViewModel keeps the `Future` of each pending request and cancels it with interruption, so a blocked Model call can stop early; dropping its late reply is what makes the UI correct either way. The mock Model's delay must give way to an interrupt (today it waits with `CompletableFuture.join()`, which does not), and a call stopped that way does not show an error. `Thread.sleep` stays banned (`AntiSlopRulesTest`).
- Works the same in the Demo session (mock Model) and in a normal Session with `model.provider=mock`; with no Model there is never anything to cancel.
- `GLOSSARY.md`: add **Cancel** only if it is used as a domain word beyond the button's label.

## Done when

- ViewModel tests (queued executor, stub Model): the cancel control shown only while the shown Card has a pending request or a recording; `X` cancelling every pending request of the shown Card and leaving the loading state; a request on another Card still landing; a running recording discarded without a Model call; a late reply after a cancel dropped (no result, no landing, no error); a cancelled Follow-up removed and its question back in an empty field; a cancelled evaluation keeping the earlier one; the actions usable again after a cancel; `X` inactive with nothing to cancel; the `X` row in the Shortcut overlay.
- A `core` test: an interrupted mock Model call returns early.
- [backend-handoff.md](../backend-handoff.md), in its own commit, says that a call can be cancelled by interrupting its thread, that an implementation should stop its HTTP call on interrupt, and that a reply after a cancel is thrown away.
- `CLAUDE.md` "Done" holds.

## Answer
