Type: task
Status: resolved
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

`X` and a cancel button in the AI panel's bar cancel the shown Card's pending requests and its running recording.

- **ViewModel.** `AiPanelViewModel.cancel()` empties the shown Card's pending requests and discards a recording on it without a Model call. Each pending request is a `Request` in `CardResults.pending` (now a `Map<AiAction, Request>`). A `Request` holds its `FutureTask` and an undo. A reply or a failure lands only while its own `Request` is still pending (`pending.remove(action, request)` on the UI thread), so a late one is dropped. The undos: a new Follow-up leaves the chat, and its question goes back into the field when the field is blank; a cancelled retry of a failed Follow-up shows its earlier error again; an evaluation puts back the Card's earlier `Recording`, so the earlier Evaluation stays. Mnemonic, Condense and Translate need no undo, because the error line was already cleared when they were asked and nothing else changed. `cancelShown()` drives the button. `cancelText()` gives "Cancel the AI requests (X)" / "Anuluj zapytania do AI (X)". The `X` `Shortcut` (`ai.cancel`) is active only while `cancelShown()` holds; it does not fire while typing in the chat field. The overlay lists every Round shortcut, active or not, so the `X` row is always there, like `Enter`.
- **No interruption yet.** The ticket asks for `Future.cancel(true)`, but Error Prone's `Interruption` check, an error in `config/errorprone.cfg`, rejects it, and Checkstyle forbids `@SuppressWarnings`. The ViewModel calls `cancel(false)`: a queued call never runs, and a running call runs to its end before its reply is dropped. The UI is the same either way. See Next.
- **Mock Model.** Its delay now waits on `new CountDownLatch(1).await(delay, NANOSECONDS)`. An interrupt stops it at once and throws `ModelException("The call was cancelled.")` with the flag restored, so the four methods that did not declare `throws ModelException` now do. `MockModelTest` interrupts a one-hour call and checks that it throws at once and keeps the interrupt.
- **View.** `AiPanelView` puts a flat `#ai-cancel` button (`Material2OutlinedAL.CLOSE` plus an `X` key badge, both inside the button) after the gear, shown while `cancelShown()` holds. Its tooltip and accessible text are `cancelText()`. It cancels on mouse press and consumes the press, release and click, so the header does not toggle the panel. `onAction` also cancels, for accessibility. No TestFX test covers it, and it was not seen running.
- **Tests.** `AiPanelViewModelTest` covers every item of the ticket's list. To test a late reply, the test's `UiThread` can hold replies: the Model has replied, `X` comes, then the reply is let through. `RoundViewModelTest` and the AI overlay test have the `X` row.
- `GLOSSARY.md` is unchanged: Cancel is only the button's label and the key's name.
- [backend-handoff.md](../backend-handoff.md) has a Cancel section, committed on its own.

Next: the human decides whether `Future.cancel(true)` may be used. To allow it, either drop `-Xep:Interruption:ERROR` from `config/errorprone.cfg`, or let Checkstyle accept `@SuppressWarnings("Interruption")` on `AiPanelViewModel.Request.cancel()`. Then change `call.cancel(false)` to `call.cancel(true)`. That is safe with the app's virtual-thread-per-task executor, because each task has its own thread. Until then a cancelled real call keeps running, and costs its tokens, until it ends. The hand test should check the cancel button beside the gear: whether `CLOSE` reads well there, that the gear and both sweeps stop at once, and that a click does not collapse the panel. Ending the Round while recording still does not stop the recording (ticket 09's Next); `X` before `Esc` does.
