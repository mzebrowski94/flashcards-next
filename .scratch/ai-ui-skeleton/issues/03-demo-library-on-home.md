Type: task
Status: ready-for-agent
Blocked by:

# Demo session on Home

## Question

Add "Demo session – AI features" to Home, opening a bundled demo Library so the AI features can be tried with no Library and no Model of the user's own.

- **Home** gets a fourth choice: `1` New session, `2` Resume session, `3` Demo session, `4` Exit, with an icon (Ikonli Material 2, for example `Material2OutlinedMZ.SCIENCE` or `Material2OutlinedAL.AUTO_AWESOME`), a label and a key badge like the others; it joins Home's `Highlight` between Resume and Exit.
- **The demo Library**: two Categories, "Java" and "Best Practices", each holding one Deck of five Cards, written in English in the provisional card format (`ProvisionalCardFormat`: numbered bold questions) as `.md` resources. Answers use some Markdown (a list, inline code, a short code block) and are long enough that Condense makes sense. The resources are copied to a fresh temp folder and scanned like any Library, so Session setup, the Round and the summary work unchanged.
- The Demo session opens Session setup with every Deck selected and Review mode chosen, so `Enter` starts it. The Library row shows "Demo – AI features" / "Demo – funkcje AI" instead of the temp path. Change folder and Rescan work as usual (Change folder leaves the demo).
- The Demo session is never remembered for Resume: the remembered Session stays what it was.
- How the Demo session reaches the Round's Model is [AI panel on the Round](05-ai-panel-in-the-round.md)'s; this ticket only lets later code tell a Demo session from a normal one.
- `GLOSSARY.md` gets **Demo session**.

## Done when

- ViewModel tests show: the four Home choices with their keys and the `Highlight` order; the Demo session opening Session setup with ten Cards in two Categories all selected and Review chosen; the Library row's demo name; Resume still offering the earlier Session after a Demo session was started.
- A test reads the bundled demo Library through `LibraryScanner` and finds 2 Categories, 2 Decks, 10 Cards, no unreadable file.
- `CLAUDE.md` "Done" holds.
