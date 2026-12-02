Type: task
Status: resolved
Session: 57f824ef-72a0-43e7-a2ab-07c71c0d4fba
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

## Answer

Home has a fourth choice, "Demo session – AI features" (`3`, icon `Material2OutlinedMZ.SCIENCE`; `AUTO_AWESOME` is not in Ikonli 12.4's Material 2 pack), between Resume and Exit in the `Highlight`; Exit moved to `4`.

- **The demo Library** lives in `core/src/main/resources/dev/projectf/core/library/demo/`: `Java/Core Java.md` and `Best Practices/Clean Code.md`, five Cards each. Every answer has a list and inline code; most have a short `java` code block.
- **The `DemoLibrary` port** (`core`, `DemoLibrary.bundled()`) copies these resources into a fresh temp folder (`projectf-demo-*`, deleted on exit) on each Demo session; `BundledDemoLibrary` names the two files, because a classpath folder cannot be listed inside a jar. A new demo Deck needs a line there.
- **`SessionSetupViewModel.openDemo(Path)`** chooses Review, selects every Deck once the scan lands, and sets a `demo` flag; `open` (so Change folder too) and `resume` clear it, Rescan keeps it. With the flag on, the Library row reads "Demo – AI features" / "Demo – funkcje AI" (`setup.demoLibrary`) and `start()` does not remember the Session.
- **For [AI panel on the Round](05-ai-panel-in-the-round.md):** `SessionSetupViewModel.demo()` (an `ObservableBooleanValue`) tells a Demo session from a normal one. Nothing reads it yet; ticket 05 decides how the Round gets it (for example a flag passed to `RoundViewModel.start`).
- Tests: `DemoLibraryTest` (core) scans the copy: 2 Categories, 2 Decks, 10 Cards, nothing unreadable. `HomeViewModelTest` now scans with the real `LibraryScanner` and covers the four choices and their `Highlight` order, the Demo session's tree, summary and Review, the Library row in both languages and after Change folder, and Resume after a Demo session. `AppTest` walks the Home `Highlight` over the new row.

Next: the copy runs on the UI thread when the user picks the Demo session (two small files); an `UncheckedIOException` from a full or read-only temp folder is not caught and shows no message. Change folder from the demo starts the chooser in the system temp folder, not the user's home. Both are worth a look in the human's hand test.
