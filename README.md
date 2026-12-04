<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/logo-dark.svg">
    <img src="docs/images/logo-light.svg" alt="Flashcards NEXT" width="489">
  </picture>
</p>

> [!WARNING]
> **The AI backend is still a TODO.**
>
> To see the AI features, pick **Demo session – AI features** on the home screen: it answers with canned replies, and Voice answer is simulated (no microphone yet).

Built on my [javafx-agent-starter](https://github.com/mzebrowski94/javafx-agent-starter) template: a JavaFX skeleton plus a harness that keeps AI coding agents (Claude Code) honest. The build gates, hooks and agent workflow all come from there; [`docs/harness.md`](docs/harness.md) walks through them.

## What it is

A desktop flashcards app for your own Markdown notes. Point it at a folder, and every `.md` file in it becomes a deck of cards (subfolders become categories). Then:

- **Review** every card one by one, in order or shuffled, or take a short **Quiz** with a random sample.
- Turn on **Hints** to see the first few words of the answer before the whole thing.
- Use the **AI panel** on a card:
  - **Ask** (`1`): chat with the AI about the card, e.g. "can you show an example?".
  - **Translate** (`2`): the answer in Polish or English, in its own tab next to the original.
  - **Mnemonic** (`3`): a short memory aid shown under the answer.
  - **Condense** (`4`): the answer cut down to its key points, in its own tab.
  - **Voice answer** (`5`): say your answer out loud and get a verdict, a score and feedback. Works before you reveal the answer, too.
- Drive it all from the keyboard: `F1` shows every shortcut.

![The demo session: home, session setup, a card with a hint, the answer, then Translate, Mnemonic, Condense, Ask, Voice answer and the round summary](docs/images/demo.gif)

## Try it

You need **JDK 25**. Maven comes with the wrapper. Then, from the repo root:

```
./mvnw -q -Prun -pl ui -am package -DskipTests
```

It builds the app and starts it, and it's the same line in PowerShell, Git Bash or a Linux shell (in `cmd.exe`, drop the `./`). The first run downloads the dependencies, so give it a minute.

👉 **To test the AI features, pick "Demo session – AI features"** (or press `3`) on the home screen. It opens two sample decks with every AI action wired to a mock Model.

## Commands

| Command | What it does |
|---|---|
| `./mvnw -q -Prun -pl ui -am package -DskipTests` | Builds and starts the app. |
| `./mvnw verify` | Runs every check: compiler, Error Prone, NullAway, Checkstyle, Spotless, ArchUnit and the tests. Green means done. |
| `bash .claude/scripts/verify.sh` | What agents run: formats the code, then runs `verify` and prints only the errors. |

## License

MIT, see [LICENSE](LICENSE).
