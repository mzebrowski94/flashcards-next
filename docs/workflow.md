# Workflow

## When `verify` or a test fails

1. Read the actual error: the first one in the output, not the build summary.
2. Look for its symptom in the table below. A matching row's cause beats the message's suggestion.
3. State the cause in one sentence before you edit.
4. Test one hypothesis per attempt.
5. After two failed fixes, stop. In your final message report the error, each hypothesis and what it showed.

When a row matched, set its `Last hit` to the current month.

## Known failures

Rows come from failures actually hit. `Last hit` is `YYYY-MM`. Rows older than six months are deleted in the `/upgrade-deps` session.

| Symptom | Cause | Action | Last hit |
|---|---|---|---|
| `./mvnw` on Linux: "Failed to validate Maven distribution SHA-256, your Maven distribution might be compromised" | `unzip` is not installed, so `mvnw` downloads the `.tar.gz` and checks it against the `.zip` checksum in `.mvn/wrapper/maven-wrapper.properties` (MWRAPPER-97). | Install `unzip` and run again. Do not change `distributionSha256Sum`. | 2026-11 |
| A scripted text replacement (`sed`, Python `str.replace`) on a file that `verify.sh` already ran over changes nothing, and the same compile error comes back | `verify.sh` formats first (Spotless), so the file no longer holds the text as it was written, and the replacement matched nothing | Read the lines again before replacing, or edit with the Edit tool, which fails when the text is missing. | 2026-12 |
| A `\n` escape written through the Bash tool (a quoted heredoc fed to Python, or `python -c '...'`) lands in the file as a real line break, e.g. a `.properties` value split over two lines or "unclosed string literal" from google-java-format | On Windows the Bash tool turns `\\` in the command text into `\` before the shell runs it, so `"\\n"` reaches Python as `"\n"` | Write text that holds backslash escapes with the Write or Edit tool, not through a Bash command. | 2026-12 |
