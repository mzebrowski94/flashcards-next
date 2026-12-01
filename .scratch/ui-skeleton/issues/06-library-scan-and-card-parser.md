Type: task
Status: resolved
Session: 117a4b9c-2955-46e0-ae2d-50901d2358b3

# Library scan and provisional card parser

## Question

In `core`, read a Library folder into its Categories, Decks and Cards. No JavaFX.

- **Scan**: recursive. A folder is a Category (any depth), a `.md` file (extension case-insensitive) is a Deck named after its file name without the extension. Hidden files and folders are skipped. A Deck with no Cards is left out; so is a Category with no Deck below it. Order: Categories first, then Decks, each alphabetical, case-insensitive and locale-aware.
- **Provisional card format**, behind a port so a later format replaces only its implementation:
  - A question is a line matching `^\d+\.\s+\*\*(Q:\s*)?(.+?)\*\*\s*$`; the question text is group 2 (the `Q:` prefix dropped).
  - The answer is every line after it up to the next question line or the end of the file, blank lines at both ends trimmed, the Markdown kept as written.
  - Lines before the first question are ignored.
  - UTF-8, with or without a BOM; LF or CRLF.
- **Errors**: a file that cannot be read does not stop the scan. The result lists it with its path and reason, for the setup screen to show.
- The scan is a plain synchronous call; moving it off the UI thread is the ViewModel's job (ticket 07).
- Each Card knows its Deck and its Category path, for the Round screen's breadcrumb.

## Done when

- Tests over synthetic fixtures in `core/src/test/resources` show: the hierarchy and its order, card counts, empty Decks and Categories left out, the `Q:` prefix dropped, multi-line Markdown answers kept, CRLF and BOM handled, an unreadable file reported without stopping the scan.
- `GLOSSARY.md` has Library, Category, Deck and Card.
- `CLAUDE.md` "Done" holds.

## Answer

Package `dev.projectf.core.library` in `core`:

- `LibraryScanner` (port) with `scan(Path root)` returning a `Library`; `LibraryScanner.fileTree(CardFormat, Locale)` builds the file-tree implementation. The composition root wires it, for example `LibraryScanner.fileTree(CardFormat.provisional(), Locale.getDefault())`.
- `CardFormat` (port) with `read(Path file, String deck, List<String> categoryPath)`, throwing `IOException`; `CardFormat.provisional()` is the provisional format. It reads the file itself, so the encoding rules (UTF-8, optional BOM, LF or CRLF) belong to the format and a later format replaces them with it.
- Records: `Library(root, categories, decks, unreadable)`, `Category(name, categories, decks)`, `Deck(name, file, cards)`, `Card(question, answer, deck, categoryPath)`, `UnreadableFile(path, reason)`. Every list is an immutable copy, already in display order.
- A Card holds its Deck's name and the Category names from the Library root down (empty for a Deck directly in the Library), not the `Deck` itself: records cannot point at their parent.
- Order uses `java.text.Collator` for the given `Locale` (Polish puts `Ćwiczenia` after `Cyfry`); case only breaks ties.
- Hidden means a name starting with `.` or `Files.isHidden`. A folder that cannot be listed is reported like a file and the scan goes on; a missing root gives an empty Library with one `UnreadableFile`.
- `UnreadableFile.reason` is English text from core ("not UTF-8 text", or the exception type and message), not a translated string.
- The CRLF and invalid-UTF-8 fixtures are marked `-text` in `core/src/test/resources/.gitattributes`, so git does not normalize them.

Next: ticket 07 should map `UnreadableFile.reason` to an i18n message, or core should return a reason enum; that choice belongs to whoever designs the setup screen's error list. Which `Locale` orders names (the JVM default or the current UI language, rescanning on `Ctrl+L`) is open; the scanner takes it as a parameter either way.
