Type: grilling
Status: ready-for-human
Blocked by:

# Implementation tickets

## Question

How does the build slice into `ready-for-agent` implementation tickets in this effort, so `/afk` can work through them in order? Every decision behind them is closed in the map's Decisions so far, except the Anthropic tuning that waits on [Prompts against Claude](12-prompts-against-claude.md). Settle:

- The slices and their order, each one session big and each leaving `verify` green: for example the `model` module and its fence, the binder's `Duration` branch, the hyphenated enum spelling and `Provider` defaults, the `ModelConfig` check, the configuration write (`ConfigBinder.properties` and the line-by-line atomic write), `CredentialStore` and the Windows FFM adapter, the LangChain4j `Model` with the prompt templates and the failure mapping, `cancel(true)`, the Settings screen from [Settings screen](11-settings-screen.md) (and whether its ViewModel and View are one slice or two), the Model swap without a restart, the Voice answer toast.
- Which slices AFK cannot do alone and what the human does first: creating the `model` module edits the root `pom.xml` and `CLAUDE.md`; the `Interruption` exemption goes in `config/checkstyle.xml`; a new dependency (LangChain4j) is the human's.
- Which slice waits on [Prompts against Claude](12-prompts-against-claude.md) (the Anthropic reply limits, a template change if any), so the rest need not.
- What each ticket's acceptance names: the behaviour a View can see, the ADRs it amends, its `Config-Key:` trailers.
