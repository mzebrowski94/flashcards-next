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
| AFK run: a ticket `blocked` with "session ended: success", its `target/afk/<ticket>.json` result `You've hit your 5-hour limit · resets …`, and every ticket after it skipped | `claude -p` ends a session stopped by the account's usage limit with subtype `success`, so `afk.sh` read it as a session that ended without resolving its ticket: it blocked the ticket and stashed its diff. | `afk.sh` (`usage_limit`) now leaves such a ticket claimed and stops the run; rerun after the reset. If it recurs, widen `usage_limit` to the new result, then reopen by hand: `Status: claimed` with its `Session:` line, `git stash apply` the `afk blocked: <ticket path>` stash, rerun. | 2026-12 |
| A ViewModel test that presses `Enter` on the Round summary sees no new Round (e.g. "Expected size: 2 but was: 0" from the next Round's questions) | The summary ignores `Enter` for half a second after it opens, measured on its injected `InstantSource`; a test clock that does not move keeps `Enter` ignored | Press `1` or `R` when the test is not about `Enter`, or move the test clock 500 ms past the summary's opening. | 2026-12 |
| `Space` on a focused `TreeView` row does nothing, although the View's `setOnKeyPressed` handler for `Space` toggles the selected row | `TreeViewBehavior` maps plain `Space` to `toggleFocusOwnerSelection()`, which deselects the selected row; its handler runs before the `onKeyPressed` handler on the same node, so the View finds no selected row | Handle the key in an `addEventFilter(KeyEvent.KEY_PRESSED, …)`, act on `getFocusModel().getFocusedItem()` and consume it. | 2026-12 |
| `node.requestFocus()` when a screen opens leaves the focus where it was, with no error | `requestFocus` ignores a node that is not visible; Session setup's tree is hidden for a moment as it opens, because `empty()` holds until the scan sets `loading` | Request the focus again when the node becomes visible: make its `visibleProperty()` a dependency of the focus target (`PanelFocus`). | 2026-12 |
| A headless TestFX drag (`robot.drag(…).moveTo(…).drop()`) over a View does nothing: no selection, `Clipboard.getString()` is `null`, although `MOUSE_PRESSED` and `MOUSE_DRAGGED` reach the node | The headless glass robot sends `MOUSE_DRAGGED` with `isPrimaryButtonDown()` false, so a drag handler that checks the button state ignores every drag | Remember the primary press in the `MOUSE_PRESSED` handler and forget it on `MOUSE_RELEASED` (`TextSelection`), instead of reading the button state of the drag event. | 2026-12 |
| A long Bash command (`python - <<'EOF'` with a multi-edit script) fails at once with "unexpected EOF while looking for matching `''", and none of its edits ran | Not diagnosed; the script held Python `'''` strings, Java string literals and `\n` escapes, which the Bash tool's handling of the command text does not survive | Write the script to `target/` with the Write tool, run it with `python target/<script>.py`, then delete it. | 2026-12 |
| `./mvnw -q … install` stops with "COMPILATION ERROR : warnings found and -Werror specified" and names no file | `-q` hides the `[WARNING]` line that holds the cause, e.g. Error Prone `[MissingSummary]` on a public `///` Javadoc made of `@param` lines only | Rerun the module without `-q` (`./mvnw -o -pl <module> compile … \| grep WARNING`) and fix the named line; in a class, prefer no Javadoc at all (Checkstyle `noComments`) | 2026-12 |
