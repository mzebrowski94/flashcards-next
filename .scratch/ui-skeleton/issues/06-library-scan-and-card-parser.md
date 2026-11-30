Type: task
Status: ready-for-agent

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
