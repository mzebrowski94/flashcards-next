Type: task
Status: ready-for-agent
Blocked by: 12, 19

# Anthropic tuning

## Question

Apply what [Prompts against Claude](12-prompts-against-claude.md) settles for the Anthropic Provider: its reply length limit per AI action (`max_tokens` also holds the thinking), a template change if Claude needs one (one template per AI action serves every Provider), and the suggested Model name as Settings' prompt text if it names one. If it settles that nothing changes, resolve this ticket with that and no diff.

## Done when

- `model` tests on the fake server: the Anthropic request carries the new limits; every Provider still renders the same templates.
- `CLAUDE.md` "Done" holds.
