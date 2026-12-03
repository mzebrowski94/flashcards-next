# AI UI skeleton

## Destination

On `main`, the Round has an AI panel with five AI actions (Ask, Translate, Mnemonic, Condense, Voice answer) working against a mock Model, with its disconnected, loading and error states, a Cancel for the shown Card's requests, and AI results kept per Card for the app run; Home has a "Demo session – AI features" entry. [Backend handoff](backend-handoff.md) is ready to feed the session that specifies the real Model backend. No real model is called.

## Notes

- **Execution override**, as in [UI skeleton](../ui-skeleton/map.md): this map carries implementation. `Status: ready-for-human` tickets are HITL, worked with the human through `/wayfinder`; `Status: ready-for-agent` tickets are for `/afk`. Each ticket body is its spec.
- **Standing conventions.** The Notes of [UI skeleton](../ui-skeleton/map.md) still hold: i18n through the PL and EN bundles, keyboard rules (digits for choices, plain keys do not fire while typing, key badges), testing (ViewModel tests for what a user sees, headless TestFX only where wiring is the risk), state in `state.properties` is not configuration, a new dependency only in a HITL ticket. The design tokens are in [Look and feel](../ui-skeleton/issues/02-look-and-feel-prototype.md); the AI panel's own look is the answer of [AI panel look and feel](issues/02-ai-panel-prototype.md).
- **Product language.** Each term goes into `GLOSSARY.md` in the commit that first uses it.
  - **Model**: the language model the app talks to; connected or not.
  - **AI panel**: the bottom panel of the Round that holds the AI actions.
  - **AI action**: one button of the AI panel: Ask, Translate, Mnemonic, Condense, Voice answer.
  - **Voice answer**: the user's spoken answer to the question, recorded with `5` (simulated in this skeleton) and sent to the Model with the Card.
  - **Evaluation**: the Model's verdict (Correct, Partly correct, Incorrect), score in %, feedback and transcript for one Voice answer.
  - **Condensed answer**: the answer shortened to its key points. Never "summary" (that is the Round summary).
  - **Translation**: the answer in the other language (PL or EN).
  - **Mnemonic**: a short memory aid for the Card.
  - **Follow-up**: a question the user asks the Model about the Card, with its reply. Never "question" (that is the Card's).
  - **AI results**: everything AI actions produced for one Card.
  - **Demo session**: the Session over the bundled demo Library, whose Model is always the mock.
  - UI words, EN / PL: "AI" panel title; "Ask" / "Zapytaj", "Translate" / "Przetłumacz", "Mnemonic" / "Mnemotechnika", "Condense" / "Skróć", "Voice answer" / "Odpowiedz głosem"; tabs "Answer" / "Odpowiedź", "Condensed" / "Skrót", "Translation" / "Tłumaczenie"; "Demo session – AI features" / "Sesja demo – funkcje AI". Tickets may refine wording.
- **Keys on the Round**, added to the ui-skeleton table: `0` collapses or expands the AI panel; `1` Ask, `2` Translate, `3` Mnemonic, `4` Condense, `5` Voice answer (starts and stops the recording), `X` cancels the shown Card's AI requests and recording. Home: `1` New session, `2` Resume, `3` Demo session, `4` Exit.
- **The Model port** lives in `core`, blocking, one method per AI action; ViewModels call it off the UI thread with the existing executor and `UiThread`. Adapters: `NoModel` (disconnected) and `MockModel` (canned replies after a delay, no `Thread.sleep`: `AntiSlopRulesTest` bans it). Normal Sessions use the Model the configuration names ([First configuration key: the Model connection](issues/01-first-configuration-key.md); `NoModel` until then); the Demo session always uses `MockModel`.
- **AI results lifetime.** In memory for the app run, keyed by Card: they survive "Again", "New quiz" and going back with `←`; never written to disk.
- **When AI actions run.** Only once the whole answer shows (after the Hint step with Hints on). A request keeps running when the user leaves its Card and its result lands on that Card. The loading animation shows only while the shown Card has a pending request. One pending request per AI action per Card; the others stay usable. A failed request shows a short error with a retry.
- **Backend handoff.** Every ticket that settles something the backend will implement against (port signatures, what each AI action sends, config keys, failure handling) appends it to [backend-handoff.md](backend-handoff.md) in its own commit.

## Decisions so far

<!-- the index: one line per closed ticket, enough to judge relevance, then zoom the link for the detail the ticket holds -->

- [AI panel look and feel](issues/02-ai-panel-prototype.md): a row of four large buttons under a slim "AI" bar, a rotating gradient sweep on the border while loading, underline tabs, the Mnemonic and a bubble chat scrolling with the answer, and a glide to each new result
- [Demo session on Home](issues/03-demo-library-on-home.md): Home `3` opens the bundled demo Library (`DemoLibrary` port in `core`, copied to a temp folder) in Session setup, all Decks selected, Review; never remembered; `SessionSetupViewModel.demo()` marks it for ticket 05.
- [Model port and the mock Model](issues/04-model-port-and-mock-model.md): `Model` port in `core.model` (blocking, `ModelException`, `FollowUp` record); `Model.none()` and `Model.mock()` (1.5 s, canned replies for the demo Cards, templates otherwise, "fail" fails a Follow-up).
- [AI panel on the Round, with the Mnemonic](issues/05-ai-panel-in-the-round.md): `AiPanelViewModel` holds the AI results per Card for the app run, `RoundViewModel.start(…, demo)` picks `Model.mock()` or `Model.none()`; Mnemonic end to end with loading sweep, error and retry, glide; Ask, Translate, Condense drawn and keyed but inert.
- [First configuration key: the Model connection](issues/01-first-configuration-key.md): `ModelConfig` (`model.provider` none | mock, `model.endpoint`, `model.name`) bound by `ConfigBinder` from `ModelConfig.properties` and `config.properties` beside `state.properties`; a bad file means no Model and a toast on Home; the hook wants `Config-Key:` per key in `*Config.properties`.
- [Condense: the Condensed answer in a tab](issues/06-condensed-answer-tabs.md): `AnswerTab` enum (Answer, Condensed; Translation is one more constant) with tabs, the selected tab and its reply in `AiPanelViewModel`, kept per Card; arrival on the shown Card opens the tab and glides to the top; `landings(AiAction)` per action.
- [Translate: the answer in the other language](issues/07-translation-tab.md): Translations kept per Card and target `Language`; target defaults to `Language.other()` of the UI, switched by the flag chip or `Shift+2`, remembered as `translationTarget` in `state.properties`; `AnswerTab.TRANSLATION` with the target's flag.
- [Ask: Follow-ups in a chat under the answer](issues/08-follow-ups-chat.md): the chat card under the Mnemonic, its Follow-ups kept per Card in `AiPanelViewModel`; `1` opens and focuses it, `Enter` sends, `Esc` leaves the field first; only answered earlier Follow-ups reach the Model; a failed one retries on its own bubble; `App` swallows the `KEY_TYPED` of a handled keystroke.
- [Voice answer](issues/09-voice-answer.md): `5` toggles a simulated recording on the shown Card at any step; `Model.evaluateVoiceAnswer(Card, Recording)` returns a `VoiceEvaluation` shown in a card above the Mnemonic once the whole answer shows; `AiPanelViewModel` takes an `InstantSource`, `Ticker` drives the timer; five buttons do not fit 1040 px yet.
- [Cancel](issues/10-cancel-ai-requests.md): `X` and a button after the gear cancel the shown Card's pending requests and recording; each `Request` has an undo, and a late reply lands only while its own `Request` is pending; `Future.cancel(false)` for now, because Error Prone's `Interruption` rejects `cancel(true)`; the mock's delay gives way to an interrupt.

## Not yet specified

- Follow-ups after the human's hand test of tickets 06-08 and their follow-up commit (wording, spacing, the `T` badge on the tab bar, the chat field's focus, how the panel fits the minimum window of 1040 × 720 with a long answer and a chat), and whether the flag chip on the Translate button should stay usable while the button is disabled.
- Whether a long Condensed answer or Translation in the answer card, or the AI panel itself, needs a size limit once real replies are longer than the mock's. The chat's message list already scrolls on its own, capped at 35 % of the Round's height.

## Out of scope

- The real Model backend: provider choice, HTTP client, prompts, API keys and secrets, streaming, cost limits. A separate session, fed by [backend-handoff.md](backend-handoff.md).
- A Settings screen for Model parameters (a later stage, per the human).
- Writing AI results to disk, or any cache across app runs.
- Translating the question, and languages other than PL and EN.
- Real microphone capture and speech-to-text for the Voice answer: the skeleton simulates the recording; what a `Recording` carries is a backend decision.
