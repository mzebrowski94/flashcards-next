Type: task
Status: ready-for-agent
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
