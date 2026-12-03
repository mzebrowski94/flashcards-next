# Backend handoff: AI features

Context for the session that specifies the real Model backend. The UI skeleton ([map](map.md)) builds everything up to a `core` port, with a mock behind it. Tickets append facts here as they settle them; the newest facts win.

## The human's brief (2026-12-02)

- AI features are reached from the Round, in a bottom panel above the row of navigation buttons.
- The Model connection is configured in a `.properties` file for now; a Settings screen for its parameters comes later.
- With no Model connection the panel starts collapsed; expanded, it says a connection is required.
- Large buttons with icons, one per feature. While waiting for a reply: an animated border on the panel and a spinning gear in its corner.
- AI results stay on a Card for the app run: going back to a Card shows them again.
- Features:
  - **Ask** (Follow-ups): a chat under the answer to ask the Model about details.
  - **Translate**: the answer in the other language; the button shows the target language's flag.
  - **Mnemonic**: a short memory aid for the Card.
  - **Condense**: the answer shortened to its key points, shown in a "Condensed" tab beside "Answer"; the tab appears after first use.
- A Demo session with 2 Categories of 5 Cards ("Java", "Best Practices") and mocked replies, so everything can be tried with no Model.

## Decided while charting (2026-12-02)

- **Port.** `core`, blocking, one method per AI action, plus whether the Model is connected. Inputs are the `Card` (question, Markdown answer, Deck, Category path); Translate also takes the target `Locale` (PL or EN); a Follow-up also takes the earlier Follow-ups on that Card and the new question. Every reply is Markdown text. Callers run it off the UI thread.
- **Failure.** A call can fail; the UI shows a short error with a retry. The port's failure type is set by [Model port and the mock Model](issues/04-model-port-and-mock-model.md).
- **Concurrency.** One pending request per AI action per Card; requests for different Cards and actions may overlap. Leaving a Card does not cancel its requests.
- **Configuration.** ADR 0001 applies: the first key brings the binder. Keys proposed: `model.provider` (`none` | `mock`, later the real providers), `model.endpoint`, `model.name`. Override file next to `state.properties` (`%APPDATA%\Flashcards\config.properties` on Windows). No API key key yet: where secrets live is a backend decision.
- **Results** are not persisted across app runs.

## Facts from the tickets

<!-- each ticket appends: what it built that the backend implements against or must respect -->

### The Model port ([ticket 04](issues/04-model-port-and-mock-model.md))

`dev.projectf.core.model.Model`, in `core`; a real backend is one more implementation of this interface, created by a static factory beside `Model.none()` and `Model.mock()`. Every method blocks; callers run it off the UI thread; calls for different Cards and AI actions may overlap, so an implementation must be thread-safe. Every reply is Markdown text.

```java
public interface Model {
  boolean connected();
  String condense(Card card) throws ModelException;                  // Condensed answer
  String translate(Card card, Locale target) throws ModelException;  // Translation; target is Polish or English
  String mnemonic(Card card) throws ModelException;                  // a short Mnemonic
  String followUp(Card card, List<FollowUp> earlier, String question) throws ModelException;
}
public record FollowUp(String question, String reply) {}
public final class ModelException extends Exception { public ModelException(String message) }
```

- **What each method receives.** `Card` is `record Card(String question, String answer, String deck, List<String> categoryPath)`: the question as plain text (it may hold inline Markdown such as backticks), the answer in Markdown, the Deck name and the Category path from the Library root. `translate` also gets the target `Locale`; `followUp` gets the earlier Follow-ups on that Card, oldest first (empty for the first), and the new question. As built, the earlier Follow-ups are those before the asked one that got a reply: a failed Follow-up is left out, and its retry is asked with the Follow-ups before it. One Follow-up per Card is pending at a time. Nothing else is sent: no UI language, no other Cards.
- **Failure.** Every AI action throws the checked `ModelException`, whose message the UI may show as is, so it should be short and free of stack details. An implementation maps its own errors (network, quota, timeout) into it. `connected()` is `false` when every call would fail; the UI uses it for the disconnected state.
- **Adapters now.** `Model.none()`: not connected; every call throws `ModelException("No Model is connected.")`. `Model.mock()` / `Model.mock(Duration)`: connected; replies after 1.5 s (the delay is injected in tests); canned replies for the ten demo Cards, matched by Deck and question (an English Translation of a demo Card is its own answer); a templated reply naming the AI action and quoting the question for any other Card; a Follow-up whose question contains "fail" (any case) throws.

### Threading and failures in the UI ([ticket 05](issues/05-ai-panel-in-the-round.md))

- **Which Model.** `App` builds one `AiPanelViewModel` with two Models: `Model.none()` for normal Sessions and `Model.mock()` for the Demo session; `RoundViewModel.start(…, demo)` picks one per Round. A configured backend replaces the first argument only (ticket 01).
- **Threading.** The ViewModel calls the port on the app's virtual-thread executor (`Executors.newVirtualThreadPerTaskExecutor()`, the same one Session setup scans with), one task per request, and hands the reply or the failure back through `UiThread` (`Platform.runLater`). Requests for different Cards, and for different AI actions on one Card, run at the same time; there is at most one pending request per AI action per Card. Nothing cancels a request: when the user moves on, it runs to its end and its result lands on its own Card. A real backend needs a timeout of its own, or a hung call keeps that button "Working…" for the rest of the app run.
- **Failures.** Only `ModelException` is caught. The panel shows a localized line per AI action ("Mnemonic failed: the Model did not answer." / "Mnemotechnika się nie udała: Model nie odpowiedział.") with a Retry, and the exception's message as the line's tooltip. An unchecked exception from the port is not caught (Checkstyle forbids catching `RuntimeException`): the thread dies and the button stays "Working…" until the app restarts, so an implementation must map every error into `ModelException`.
- **Results.** Every reply is kept in memory, keyed by `Card` (record equality), for the app run; nothing is written to disk. A Mnemonic is asked once per Card: its button then reads "Done" and does nothing.

### The Condensed answer ([ticket 06](issues/06-condensed-answer-tabs.md))

- `condense(card)` is called once per Card for the app run, on the same executor and with the same failure handling as the Mnemonic. A second Condense on that Card only switches to its tab. The reply is drawn in the answer card by the same Markdown renderer as the Card's answer, so it should use the Markdown the answers use and nothing richer.

### Configuration ([ticket 01](issues/01-first-configuration-key.md))

- **Keys.** `model.provider` (`none` | `mock`, any case; default `none`), `model.endpoint` and `model.name` (blank by default; bound into `ModelConfig` but unused until the backend). Defaults in `core/src/main/resources/dev/projectf/core/model/ModelConfig.properties`; they bind to `record ModelConfig(Provider provider, String endpoint, String name)` in `core.model`.
- **Override file.** `config.properties` beside `state.properties`: `%APPDATA%\Flashcards\config.properties` on Windows, `$XDG_CONFIG_HOME/flashcards/config.properties` (or `~/.config/flashcards/`) elsewhere. A missing file or a missing key means the default. It is read once at start; a change needs a restart.
- **A bad file** (a key that is not a component, a provider that does not exist, an unreadable file) leaves normal Sessions with `Model.none()` and shows a toast on Home with the file and the binder's message. The Demo session always uses `Model.mock()`.
- **Adding a provider.** A constant in `ModelConfig.Provider`, its case in `Model.of(ModelConfig)` (an exhaustive switch, so the compiler names the missing case), and a factory beside `Model.none()` and `Model.mock()` that receives the `ModelConfig`.
- **Adding a key.** A component on `ModelConfig` and a line in its default file; the commit names it in a `Config-Key:` trailer, or the hook rejects it. `ConfigBinder` reads `String` and enums only: a timeout as `Duration` needs the `Duration` branch first (ADR 0001 lists the types). `config.properties` is plain text in the user profile, so it is no place for an API key; where secrets live is still open.

### The Translation ([ticket 07](issues/07-translation-tab.md))

- `translate(card, target)` gets `Locale.forLanguageTag("pl")` or `Locale.ENGLISH`, nothing else; the request's target is fixed when it is asked, so a switch while it runs does not change it. Translate the answer only: the question is never sent for translation and never shown translated.
- The target defaults to English, independent of the UI language; the user switches it with the flag chip on the Translate button or `Shift+2`, and the choice is kept in `state.properties` as `translationTarget=POLISH|ENGLISH`. It is state, not configuration.
- One call per Card and target for the app run: a second Translate in the same target only opens the tab, and the other target asks again while the first stays kept. The reply is drawn by the same Markdown renderer as the answer, so it should keep the answer's Markdown structure.

### The Voice answer ([ticket 09](issues/09-voice-answer.md))

- **Port.** One more blocking method on `Model`, with two records and an enum in `core.model`:

  ```java
  VoiceEvaluation evaluateVoiceAnswer(Card card, Recording recording) throws ModelException;

  public record Recording(Duration length) {}
  public record VoiceEvaluation(Verdict verdict, int score, String feedback, String transcript) {}
  public enum Verdict { CORRECT, PARTLY_CORRECT, INCORRECT }
  ```

  `score` is 0-100 and is shown as "80 %". `feedback` is Markdown about what the answer missed or could add, drawn by the answer's renderer. `transcript` is what the Model heard, shown as Markdown under a collapsed "What you said".
- **The recording is simulated.** There is no microphone, no audio and no speech-to-text: the first `5` notes the time, the second builds a `Recording` holding only the elapsed `Duration`. The mock Model ignores the length. The backend decides what a `Recording` carries, audio bytes with their format or a transcript from speech-to-text, and where the capture lives (a port beside `Model`, or inside the adapter). The UI does not need to change: it only creates the record and passes it on.
- **Calls.** It is allowed at any step (before the reveal, in the Hint step, after it) with a connected Model. There is one recording at a time in the app, and one pending Evaluation per Card. Leaving the Card stops the recording and sends it for that Card. A new Evaluation replaces the Card's old one. A failed call is retried with the same `Recording`, so it must be safe to send twice. The Evaluation shows as soon as it lands, also while the answer is still hidden, so the feedback may name what the answer holds: the user sees it before the reveal.

### Cancel ([ticket 10](issues/10-cancel-ai-requests.md))

This replaces "Nothing cancels a request" under ticket 05.

- **What cancels.** `X`, or the cancel button in the AI panel's bar, cancels every pending request of the shown Card and discards a running recording before it is sent. Requests on other Cards keep running. A cancelled action goes back to how it was before it was asked; no error is shown.
- **A reply after a cancel is thrown away.** The ViewModel keeps each pending request's `Future`; a reply or a `ModelException` that arrives after its request was cancelled lands nowhere. So the UI is correct whatever the implementation does after a cancel.
- **Interrupt.** A call can be cancelled by interrupting the thread it runs on. An implementation should stop its HTTP call on interrupt and throw `ModelException` with the interrupt flag restored (`Thread.currentThread().interrupt()`), as `Model.mock()` does: its delay waits on `CountDownLatch.await(…)`, which gives way to an interrupt. Each call runs on its own virtual thread, so an interrupt never reaches another call.
- **As built, the ViewModel does not interrupt yet.** It cancels with `Future.cancel(false)`: a call that has not started never runs, and a running call runs to its end before its reply is thrown away. `Future.cancel(true)` is rejected by Error Prone's `Interruption` check, an error in `config/errorprone.cfg`; allowing it is the human's decision. Until then a cancelled real call still costs its tokens, and a backend that needs to stop early has to ask for that change.
