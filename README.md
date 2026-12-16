<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/logo-dark.svg">
    <img src="docs/images/logo-light.svg" alt="Flashcards NEXT" width="489">
  </picture>
</p>

<p align="center">
  <b>Desktop flashcards from your own Markdown notes, with an AI tutor on every card.</b><br>
  Run the AI on your own machine with Ollama, or in the cloud with Anthropic or any OpenAI-compatible server.
</p>

<p align="center">
  <img src="docs/images/demo.gif" alt="The demo session: home, session setup, a card with a hint, the answer, then Translate, Mnemonic, Condense, Ask, Voice answer and the round summary">
</p>

## What it is

A desktop app that turns your notes into flashcards for learning. You write questions and answers in plain Markdown files, choose the folder that holds them, and the app shows you the questions one at a time: you answer in your head, then reveal the answer to check yourself.

- Each `.md` file is a **deck** of cards, and each subfolder a **category**, so you can study a whole topic or just one deck.
- **Review** goes through every card you picked, in order or shuffled; **Quiz** asks a random sample of them.
- **Hints** show the first few words of the answer when you are stuck.
- It works entirely from the keyboard; `F1` lists every shortcut.

## AI on every card

| Key | Action | What you get |
|---|---|---|
| `1` | **Ask** | A chat about the card. |
| `2` | **Translate** | The answer in Polish or English, in its own tab. |
| `3` | **Mnemonic** | A short memory aid. |
| `4` | **Condense** | The answer cut to its key points. |
| `5` | **Voice answer** | Say your answer out loud, get a score and feedback. **Still a TODO**: only simulated in the Demo session. |

### Pick your Provider in Settings

In **Settings** (`Ctrl+,`) choose who runs the Model: **Ollama** on your own computer, **Anthropic** with your API key, or any **OpenAI-compatible** server. Settings lists the Provider's Models and tests the connection before you save. API keys go to the Windows Credential Manager, never to the config file; elsewhere set `FLASHCARDS_ANTHROPIC_API_KEY` or `FLASHCARDS_OPENAI_COMPATIBLE_API_KEY`.

> [!TIP]
> **Tested on Ollama with `gemma4:12b`**: fast, a few seconds per reply on a desktop GPU, and the answers made sense. Try it: `ollama pull gemma4:12b`, then pick it in Settings.

## Write your own decks

A numbered line in bold starts a card; everything below it, up to the next one, is its Markdown answer. Text before the first card is skipped.

````markdown
# Core Java

1. **What is the difference between `==` and `equals()` in Java?**

`==` compares two references: it is `true` only when both point to the very same object.

`equals()` compares the logical content of two objects, as the class defines it.

2. **What is the contract between `equals()` and `hashCode()`?**

When two objects are equal according to `equals()`, they must return the same `hashCode()`.
````

Copy a sample deck as a template: [Core Java](core/src/main/resources/dev/projectf/core/library/demo/Java/Core%20Java.md) and [Clean Code](core/src/main/resources/dev/projectf/core/library/demo/Best%20Practices/Clean%20Code.md).

## Try it

You need **JDK 25**. Maven comes with the wrapper. Then, from the repo root:

```
./mvnw -q -Prun -pl ui -am package -DskipTests
```

Same line in PowerShell, Git Bash or a Linux shell (in `cmd.exe`, drop the `./`). On the home screen, **Demo session – AI features** (`3`) shows every AI action on a mock Model, with nothing to set up.

## Commands

| Command | What it does |
|---|---|
| `./mvnw -q -Prun -pl ui -am package -DskipTests` | Builds and starts the app. |
| `./mvnw verify` | Runs every check: compiler, Error Prone, NullAway, Checkstyle, Spotless, ArchUnit and the tests. Green means done. |
| `bash .claude/scripts/verify.sh` | What agents run: formats the code, then runs `verify` and prints only the errors. |

## How it's built

Built on my [javafx-agent-starter](https://github.com/mzebrowski94/javafx-agent-starter) template: a JavaFX skeleton plus a harness that keeps AI coding agents (Claude Code) honest. The build gates, hooks and agent workflow all come from there; [`docs/harness.md`](docs/harness.md) walks through them. The Model connection runs on [LangChain4j](https://github.com/langchain4j/langchain4j).

## License

MIT, see [LICENSE](LICENSE).
