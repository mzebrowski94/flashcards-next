Type: task
Status: ready-for-agent
Blocked by: 20, 22

# Settings: the API key

## Question

The key parts of [Settings screen](11-settings-screen.md), with the rules of [Where the key lives](07-where-the-key-lives.md):

- The Provider list's key lines: "Key stored (…ab12)", "Key from the environment", "No key yet", "No key (optional)", "No key needed".
- The API key field for Anthropic and OpenAI-compatible: stored (the row with Replace and Delete; Delete removes the entry at once), from the variable, none, no credential store (disabled, the variable line). A typed key is saved to the store on Save, after the `model.*` lines and before the swap; a failed store write swaps nothing. Anthropic with no key refuses Save. A typed key counts as a change for the leave question and resets on a Provider switch.
- The cloud line for Anthropic and OpenAI-compatible.

## Done when

- ViewModel tests (fake store, injected environment): each key state in the list and the field; Replace and "Keep the stored key"; Delete falling back to the variable; Save order (file, key, swap) and a failed key write swapping nothing; Anthropic refused without a key; the cloud line per Provider; a stored key never shown beyond its last four characters.
- Hand check by the human: a key saved on Windows, the app restarted, Claude answers.
- `CLAUDE.md` "Done" holds.
