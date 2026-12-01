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

**Shortcut**: a key combination that runs an action, either global or declared by the current screen.
_Avoid_: hotkey, accelerator, key binding.

**Shortcut overlay**: the panel, opened with `F1` or `?`, that lists the global Shortcuts and the current screen's.
_Avoid_: help dialog, cheat sheet.
