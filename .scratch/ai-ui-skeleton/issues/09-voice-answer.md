Type: task
Status: ready-for-agent
Blocked by: 05, 06, 08

# Voice answer: speak the answer and let the Model evaluate it

## Question

`5` (and a fifth AI action button, "Voice answer") lets the user say their answer to the shown Card's question aloud; the Model evaluates it against the Card's answer. The recording is **simulated**: no microphone, no audio, no speech-to-text in this skeleton. The toggle, the timer, the animations and the evaluation all work against the mock Model, so the whole flow can be tried in the Demo session.

- **Button.** A fifth button in the AI panel's row, after Condense, drawn like the other four ([AI panel look and feel](02-ai-panel-prototype.md)): `Material2OutlinedMZ.RECORD_VOICE_OVER` (the speaking head), "Voice answer" / "Odpowiedz głosem", key badge `5`. A new `AiAction` constant `VOICE_ANSWER("5", …)`, a `Shortcut` listed in the Shortcut overlay like `1`-`4`. Check that five buttons fit the minimum window (1040 × 720).
- **When.** Usable any time on a Card with a connected Model: before the answer is revealed, in the Hint step, and after the reveal (unlike `1`-`4`, it does not wait for the whole answer). Disabled with no Model (a normal Session with `model.provider=none`), like the other actions.
- **Toggle.** The first `5` starts the recording; the next `5` stops it and sends it to the Model. While recording, the button's status line reads "Recording… 0:07" / "Nagrywanie… 0:07" (elapsed time, ticking each second). Stopping does not reveal the answer.
- **Animation.** While recording, the rotating gradient sweep of [AI panel on the Round, with the Mnemonic](05-ai-panel-in-the-round.md) (`AiSweep`) runs on the Voice answer button's border, not on the panel, and the gear does not spin. Once the recording stops, the button's sweep fades out and the panel's usual loading state (panel sweep, spinning gear, "Working…") takes over until the evaluation lands. Reuse `AiSweep` for the button rather than writing a second sweep.
- **Leaving the Card while recording** stops the recording and sends it for the Card it was recorded on, as any request keeps running when the user moves on. Only one recording at a time in the app.
- **Model port.** One more blocking method on `Model`: `VoiceEvaluation evaluateVoiceAnswer(Card card, Recording recording) throws ModelException`. `Recording` is a record in `core.model` holding only the recording's length (`Duration`) for now; the audio, or a transcript, is the backend's to add. `VoiceEvaluation` is a record: `Verdict verdict` (`CORRECT`, `PARTLY_CORRECT`, `INCORRECT`), `int score` (0-100), `String feedback` (Markdown: what was missing or could be added), `String transcript` (what the Model heard). `NoModel` throws as for the other actions.
- **Mock Model.** A canned evaluation for each of the ten demo Cards in `DemoReplies` / `CannedReplies`, mixing the three verdicts across the Cards (with scores to match, a transcript and feedback that fit each Card's answer), so the Demo session shows every verdict; a templated evaluation (`PARTLY_CORRECT`, 50 %) for any other Card. The recording's length is not used. The usual delay (1.5 s).
- **The evaluation** is a card in the scroll area under the answer card, above the Mnemonic, titled "Voice answer" / "Odpowiedź głosowa": the verdict ("Correct" / "Poprawna", "Partly correct" / "Częściowo poprawna", "Incorrect" / "Niepoprawna") with a colour per verdict from the existing tokens (success / warning / danger), the score as "80 %", the feedback rendered as Markdown (`AnswerText`, selectable, Zoom applies), and a collapsed "What you said" / "Twoja wypowiedź" section with the transcript. It shows **only while the whole answer shows**, so the feedback never gives the answer away before the reveal; an evaluation that lands while the answer is hidden waits for the reveal. Landing on the shown Card with the answer shown glides the Round to it (`landings(AiAction.VOICE_ANSWER)`, as for the Mnemonic and the chat). After an evaluation exists, the button's status line shows its score.
- **Kept and replaced.** The evaluation belongs to its Card with the other AI results, for the app run (`←`, "Again", "New quiz"). Recording again on a Card that has one is allowed; the new evaluation replaces the old one when it lands. One pending evaluation per Card; `5` cannot start a recording while that Card's evaluation is pending.
- **Errors.** A failed evaluation shows the panel's error line (`ai.voiceAnswer.failed`, "Voice answer failed: the Model did not answer." / "Odpowiedź głosowa się nie udała: Model nie odpowiedział.") with a Retry that resends the same `Recording`.
- **Keys while typing.** As for every plain key: `5` types in the chat field and does not toggle the recording.
- `GLOSSARY.md` gets **Voice answer**, **Recording** and **Evaluation** (the Model's verdict, score, feedback and transcript for one Voice answer).

## Done when

- ViewModel tests (synchronous or queued executor, stub Model, a fake clock or ticker for the timer): `5` starting and stopping a recording before the reveal, in the Hint step and after it; the status line ticking while recording; the Recording passed to the Model with its length; the button's own recording state, then the panel's loading state, then neither; the evaluation hidden until the whole answer shows and shown after the reveal; the glide on landing; leaving the Card while recording sending it for that Card; the evaluation kept per Card across `←` and "Again"; a second recording replacing the evaluation; `5` ignored while that Card's evaluation is pending; disabled with no Model; the error and the retry; the `5` row in the Shortcut overlay.
- A `core` test of the mock Model: a canned evaluation for each demo Card, all three verdicts present, the template for any other Card.
- [backend-handoff.md](../backend-handoff.md), in its own commit, has the new port method, the two records, that the recording is simulated (only its length is real), and that the backend decides what a `Recording` carries (audio bytes and their format, or a transcript from speech-to-text).
- `CLAUDE.md` "Done" holds.

## Answer
