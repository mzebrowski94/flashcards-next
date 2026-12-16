# Project-F

The domain language of Project-F, a desktop app whose purpose is not defined yet; each term is added in the commit that first uses it. An entry is the term in bold, a one-sentence definition, then `_Avoid_:` with the rejected synonyms.

## Language

**Library**: the folder the user picks, read into the Categories and Decks inside it.
_Avoid_: collection, root folder, workspace.

**Category**: a folder inside the Library, at any depth, that has at least one Deck below it.
_Avoid_: folder, topic, group.

**Deck**: one `.md` file inside the Library that holds at least one Card, named after its file name without the extension.
_Avoid_: set, file, lesson.

**Card**: one question and its Markdown answer, read from a Deck, that knows its Deck and Category path.
_Avoid_: flashcard, item, note.

**Card format**: the rules that turn the text of a Deck file into Cards; the current one is provisional and is replaced behind its port.
_Avoid_: parser, syntax.

**Session**: a Library, the Decks selected in it and the chosen mode with its options; what Resume reopens.
_Avoid_: run, study session, workspace.

**Demo session**: a Session over the demo Library bundled with the app, opened from Home with every Deck selected and never remembered for Resume.
_Avoid_: sample session, tutorial, trial.

**Round**: one pass through a set of Cards taken from a Session's selected Decks, in the order they are shown.
_Avoid_: game, pass, run.

**Review mode**: the mode whose Round shows every selected Card, in tree order or shuffled.
_Avoid_: study mode, learn mode.

**Quiz mode**: the mode whose Round shows a chosen number of distinct Cards drawn at random from the selected Decks.
_Avoid_: test, exam, sample.

**Round summary**: the screen a Round lands on after the answer of its last Card.
_Avoid_: results, score screen, end screen.

**Shortcut**: a key combination that runs an action, either global or declared by the current screen.
_Avoid_: hotkey, accelerator, key binding.

**Shortcut overlay**: the panel, opened with `F1` or `?`, that lists the global Shortcuts and the current screen's.
_Avoid_: help dialog, cheat sheet.

**Highlight**: the one choice of a menu that `Enter` runs (`Space` in the mode panel of Session setup), moved between the enabled choices with the arrow keys.
_Avoid_: focus, selection, cursor.

**Zoom**: the size of a Round's question and answer text, in steps of 10 % from 70 % to 200 %; kept between runs.
_Avoid_: font scale, magnification.

**Text selection**: the characters of a Round's question or answer that the user marked with the mouse, which `Ctrl+C` copies as plain text.
_Avoid_: highlight, marked text.

**Hint**: the first words of each paragraph, list item and code block of a Card's answer, shown before the whole answer when the Session has Hints on; the Session sets how many words.
_Avoid_: preview, teaser, partial answer.

**Model**: the language model the app talks to for its AI features, either connected or not.
_Avoid_: AI, LLM, assistant, backend.

**Provider**: the service that runs a Model and answers the app's calls to it: Ollama, Anthropic or any OpenAI-compatible server.
_Avoid_: backend, engine, vendor, API.

**Model connection**: what the user sets to reach a Model: the Provider, its address, the Model's name and, where the Provider needs one, a key.
_Avoid_: model config, AI settings, endpoint.

**API key**: the secret a cloud Provider requires to answer the app's calls; kept by the system or in an environment variable, never in the configuration file.
_Avoid_: token, password, secret.

**Credential store**: the system's own safe place for secrets, where the app keeps one API key per Provider; where a system has none, only the environment variable gives a key.
_Avoid_: keychain, keystore, vault, secret store.

**Failure reason**: one of the few causes of a failed call to the Model the app translates for the user: the Provider is not reachable, it rejected the API key, it has no such Model, or no reply came within the timeout. Any other failure shows its real cause as it came.
_Avoid_: error code, error type.

**Settings**: the screen where the user sets the Model connection; Save writes it and swaps the Model without a restart.
_Avoid_: preferences, options, configuration screen.

**Model list**: the names of the Models a Provider offers, asked for on Settings without spending tokens; Test connection asks for it and looks for the Model's name in it. `ModelCatalog` in code.
_Avoid_: catalog, model registry, available models.

**Follow-up**: a question the user asks the Model about a Card, together with the Model's reply.
_Avoid_: question, chat message, prompt.

**Chat**: the card under a Card's answer, titled "Ask", that holds the Card's Follow-ups and the field that sends a new one; `1` opens it, and a Card with Follow-ups shows it by itself.
_Avoid_: conversation, thread.

**AI panel**: the panel of the Round between the answer and the navigation buttons that holds the AI actions; `0` collapses or expands it.
_Avoid_: AI bar, assistant panel, toolbar.

**AI action**: one button of the AI panel that asks the Model about the shown Card: Ask, Translate, Mnemonic, Condense or Voice answer.
_Avoid_: AI feature, command, tool.

**AI results**: everything AI actions produced for one Card, kept in memory for the app run, with its pending requests and its last error.
_Avoid_: cache, history, AI output.

**Mnemonic**: a short memory aid for a Card, written by the Model and shown under its answer.
_Avoid_: tip, hint, summary.

**Condensed answer**: a Card's answer shortened to its key points by the Model, shown in the answer card under its own tab, "Condensed", beside the "Answer" tab.
_Avoid_: summary (that is the Round summary), short answer, abstract.

**Translation**: a Card's answer in the other language, Polish or English, written by the Model and shown in the answer card under its own tab, "Translation". Its target language defaults to English, whatever the UI language; the user switches it, and the choice is remembered between runs.
_Avoid_: translated answer, localisation (that is the UI language).

**Voice answer**: the user's spoken answer to a Card's question, recorded with `5` (one press starts, the next stops) and sent to the Model with the Card; it can be recorded before or after the answer shows. Simulated for now: no microphone, only the length is real.
_Avoid_: voice mode, dictation.

**Recording**: one Voice answer as captured between the two presses of `5`; for now it holds only its length.

**Evaluation**: the Model's verdict (Correct, Partly correct or Incorrect), score in %, feedback and transcript for one Voice answer, shown under the answer card as soon as it lands, before the reveal too; a new Recording's Evaluation replaces the old one.
_Avoid_: grade, assessment.
