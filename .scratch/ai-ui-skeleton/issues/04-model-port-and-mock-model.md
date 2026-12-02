Type: task
Status: resolved
Session: 7d391200-1956-405b-a3a8-5f3156ac5a3e
Blocked by: 03

# Model port and the mock Model

## Question

Add the port the AI features call, and the two adapters the skeleton runs on. The real backend implements this port later, so its shape is the main output: record it in [backend-handoff.md](../backend-handoff.md).

- **Port** in a new `core` package (fenced like the others, `package-info.java` with `@NullMarked`): blocking, one method per AI action, plus whether the Model is connected:
  - Condense: `Card` → Markdown text.
  - Translate: `Card`, target `Locale` (Polish or English) → the answer in Markdown.
  - Mnemonic: `Card` → short text.
  - Follow-up: `Card`, the earlier Follow-ups on that Card (question and reply each), the new question → reply in Markdown.
  - A failure is a checked exception of the port's own, carrying a message the UI may show.
  - Name the port and its records after the glossary (Model, Follow-up); `///` contracts on the interface and its methods.
- **`NoModel`**: not connected; every call fails.
- **`MockModel`**: connected; after a delay (1.5 s in the app, injected so tests run without it; no `Thread.sleep`, which `AntiSlopRulesTest` bans: for example a delayed executor), replies:
  - for each of the ten demo Cards of [Demo session on Home](03-demo-library-on-home.md): a canned Condensed answer, Mnemonic, and Polish and English Translation, matched by the Card's Deck and question;
  - for any other Card: a templated reply that names the AI action and quotes the Card's question, so it reads as a mock;
  - for a Follow-up: a templated reply quoting the question;
  - a Follow-up whose question contains "fail" fails, so the error state can be tried by hand.
- `GLOSSARY.md` gets **Model** and **Follow-up**.

## Done when

- Tests show `MockModel`'s canned reply for a demo Card per AI action, the templated reply for another Card, the Follow-up reply, the "fail" failure, and `NoModel` not connected and failing.
- [backend-handoff.md](../backend-handoff.md) "Facts from the tickets" has the port's signatures, the failure type and what each method receives.
- `CLAUDE.md` "Done" holds.

## Answer

The port is `dev.projectf.core.model.Model` (new fenced `core` package, `@NullMarked`), with `///` contracts on the interface and each method: `connected()`, `condense(Card)`, `translate(Card, Locale)`, `mnemonic(Card)`, `followUp(Card, List<FollowUp> earlier, String question)`, every AI action returning Markdown and throwing the checked `ModelException` (message for the UI). `FollowUp` is `record FollowUp(String question, String reply)`. The signatures are in [backend-handoff.md](../backend-handoff.md) "Facts from the tickets".

- **Adapters** are package-private, reached through factories on the port, like `DemoLibrary.bundled()`: `Model.none()` (`NoModel`: not connected, every call throws "No Model is connected.") and `Model.mock()` (`MockModel`, 1.5 s) or `Model.mock(Duration)` for tests (`Duration.ZERO`). The delay waits on `CompletableFuture.delayedExecutor` on the calling thread, then replies.
- **Canned replies** live in `DemoReplies`, one `CannedReplies` per demo Card, matched by Deck name and question text exactly as `ProvisionalCardFormat` reads them (backticks kept). Editing a demo question in `Core Java.md` or `Clean Code.md` needs the same edit there, or that Card falls back to the template.
- **English Translation of a demo Card is the Card's own answer**: the demo answers are already English, so the canned English reply is the answer unchanged; Polish is a full translation.
- **Templated replies** read `**<AI action>** (mock reply) for:` then the quoted question, e.g. `**Translate into Polish**`, `**Follow-up 2**` (the number counts the earlier Follow-ups). A Follow-up whose question contains "fail" in any case throws.
- **For [AI panel on the Round](05-ai-panel-in-the-round.md):** the App picks `Model.none()` for normal Sessions and `Model.mock()` for the Demo session; the ViewModel calls the port on its executor and shows `ModelException.getMessage()`. The mock's waits do not respond to interrupts, so shutting the executor down lets a pending mock call finish its 1.5 s.
- Tests: `MockModelTest` (all ten demo Cards scanned from the bundled Library get distinct canned replies per AI action, English is the answer, templates for another Card and for a demo question in another Deck, the Follow-up reply, the "fail" failure, the delay) and `NoModelTest`.

Next: the `ModelException` messages are English while the UI is PL/EN; ticket 05 may show its own localized error text and keep the message as detail, or the human decides the port's messages are localized by a key instead.
