Type: prototype
Status: resolved
Blocked by:

# AI panel look and feel

## Question

What do the AI panel and the AI results look like on the Round? The AFK tickets 05-08 build against what this answer records.

Build a throwaway JavaFX prototype on branch `prototype/ai-panel` (never merged), on the Round's "B Wide cards" layout and the tokens of [Look and feel](../../ui-skeleton/issues/02-look-and-feel-prototype.md), and iterate with the human on:

- **The panel**, between the answer card and the row of navigation buttons. Collapsed: a slim bar with "AI", a chevron and the `0` badge; disconnected also shows a cloud-off icon. Expanded: four large buttons (icon tile, label, key badge `1`-`4`) for Ask, Translate, Mnemonic, Condense; disconnected shows the "connect a Model" message above the four buttons drawn disabled.
- **Translate's flag**: the target language's flag (the existing `Flags`, PL or UK) on the button, and how the user switches it.
- **Loading**: an animated border around the panel (rotating colour, indicator or glow) and a spinning gear in its corner. Try two or three variants; it must read as "working", not as an error, in both colour modes.
- **Error**: a short message with a retry on the panel.
- **Results**: tabs "Answer | Condensed | Translation" above the answer card (only the tabs that exist show; with only "Answer" no tab bar); the Mnemonic as a small card under the answer; the Follow-up chat under it (bubbles or rows, the text field and a send button).
- The whole Round at the minimum window size (960 x 640) with the panel expanded, a long answer and a short chat.

## The answer records

- Sizes, spacing, colours (existing tokens or new app variables) and radii of every part above, light and dark.
- The Ikonli Material 2 icon for each AI action, the gear, the chevron and the disconnected state.
- The loading animation chosen: what moves, its duration and easing, how it stops.
- What scrolls: the answer card alone, or the answer, the Mnemonic and the chat together.
- A screenshot per state (disconnected collapsed and expanded, connected, loading, error, Condensed tab, Mnemonic, chat), light and dark, under `.scratch/ai-ui-skeleton/assets/`, linked from the answer.

## Answer

The human picked, from the prototype on the local branch `prototype/ai-panel` (worktree `.claude/worktrees/ai-panel`, never merged; it runs with `./mvnw -q install -DskipTests -Dcheckstyle.skip -Dspotless.check.skip=true && ./mvnw -q -pl ui exec:exec@run`, opens straight on a Round with a "PROTOTYPE controls" window, `F2` steps the presets): panel **A Row**, loading **A Sweep**, tabs **A Underline**, chat **A Bubbles**, scroll **A All together**. Rejected: B Tiles (about 50 px taller for nothing) and C Inline for the panel; B Dash, C Glow and D Indicator for loading; pill tabs; chat rows; the pinned text field; and "answer only" scrolling, which at 960 × 640 squeezes the answer to a strip and pushes the window's content past its edge.

The human added: **choosing an AI action scrolls to its part** of the Round (below).

### Placement

The Round column (gap 16) becomes: meta row, progress, question card, **tab bar** (only with a Condensed answer or a Translation), **the scroll area**, **the AI panel**, the row of navigation buttons. The scroll area holds, with gap 12, the answer card, the Mnemonic card and the chat card, and scrolls them together; the tab bar, the panel and the navigation row stay put.

### The AI panel

- Box: surface `-color-bg-default`, border `-color-border-default`, radius 16, padding 8 14 collapsed and 8 14 14 14 expanded, gap 10 between header, message and buttons.
- **Header** (the whole collapsed bar; min height 32, hand cursor, a click toggles): HBox gap 10: disconnected only, `CLOUD_OFF` 20 muted; "AI" 15 bold; a status label 13 muted ("Working…" / "Pracuję…" while the shown Card has a pending request; "No Model connected" / "Brak połączenia z Modelem" when disconnected and collapsed); a spacer; the gear while loading; the chevron 22 muted (`EXPAND_LESS` collapsed, `EXPAND_MORE` expanded); the key badge `0`.
- **Buttons**: one row of four, gap 10, equal widths. Each: background `-color-bg-subtle`, border `-color-border-default`, radius 12, padding 8 12 8 8; hover `-color-accent-subtle` with an accent border; disabled opacity 0.45. Inside, HBox gap 10: icon tile 40 x 40 (radius 10, accent-subtle, accent icon 22), the label 17 semibold, a spacer, for Translate the flag chip, the key badge. A pending button keeps an accent border and shows "Working…" / "Pracuję…" (12, `-color-accent-fg`) under its label.
- **Translate's flag**: a chip on the button (padding 2, radius 6, border `-color-border-default`, accent border on hover) with the target's 27 x 18 flag from `Flags`. A click on the chip or `Shift+2` switches the target without translating; the tooltip says so. The target defaults to the language the UI is not in.
- **Disconnected, expanded**: a message box above the four disabled buttons: background `-color-bg-subtle`, radius 12, padding 10 14; `CLOUD_OFF` 24 muted, the title bold ("No Model connected" / "Brak połączenia z Modelem"), the text muted ("AI actions need a Model. Set model.provider in config.properties." / "Funkcje AI potrzebują Modelu. Ustaw model.provider w config.properties.").
- **Error**: a box between the header and the buttons: background `-color-danger-subtle`, border `-color-danger-emphasis`, radius 12, padding 4 8 4 12; `ERROR_OUTLINE` 20 in `-color-danger-fg`; the text in `-color-fg-default` ("Translation failed: the Model did not answer." / "Tłumaczenie się nie udało: Model nie odpowiedział.", one per AI action); a flat "Retry" / "Ponów" button, bold, `-color-danger-fg`, `REFRESH` 18; a flat icon button `CLOSE` 18 muted that dismisses it. The error of a Follow-up stays as [Ask: Follow-ups in a chat under the answer](08-follow-ups-chat.md) specifies (on that Follow-up); it was not prototyped.

### Loading: A Sweep

- A rounded rectangle drawn over the panel's border (arc 32, i.e. radius 16; no fill; stroke 2.5), its stroke a linear gradient `-color-accent-emphasis` 0 %, `#22d3ee` 35 %, `#a855f7` 65 %, `-color-accent-emphasis` 100 %, whose direction turns one full circle every 2.4 s, linear, recomputed per frame. The two new colours become app variables, the same in both modes (proposed `-app-ai-cyan`, `-app-ai-violet`).
- The gear: `SETTINGS` 20 accent in the header, rotating 360° every 1.6 s, linear.
- It starts when the shown Card gets a pending request (the sweep fades in over 180 ms, ease-out) and stops when the shown Card has none, also on moving to another Card: the sweep fades out over 320 ms, ease-out; the gear stops and resets to 0°. It reads as "working" in both modes (screenshots).

### Results

- **Tabs** (underline): above the answer card, gap 4, a 1 px bottom border `-color-border-default` under the bar. Each tab: transparent, padding 4 12 6 12, 15 semibold, muted text; hover or selected text `-color-fg-default`; selected has a 2 px accent bottom border. "Answer" / "Odpowiedź", "Condensed" / "Skrót", "Translation" / "Tłumaczenie"; the Translation tab shows its language's flag at 80 % right of the label. Only the tabs that exist show; with only the answer, no bar. A Condensed answer or a Translation that lands on the shown Card opens its tab.
- **Condensed answer and Translation**: drawn in the answer card itself (accent edge, `AnswerText`).
- **Mnemonic**: a card under the answer card: background `-color-accent-subtle`, radius 14, padding 12 16 12 12, HBox gap 12: a tile 34 x 34 (radius 9, `-color-bg-default`, `LIGHTBULB` 20 accent), then the caption "Mnemonic" / "Mnemotechnika" (13 bold muted) over the text (`AnswerText` at 15 px).
- **Chat**: a card under the Mnemonic: surface, border, radius 16, padding 12 14, gap 10. Title "Ask" / "Zapytaj" (13 bold muted; the human renamed it from "Follow-ups" / "Dopytania"). With no Follow-ups, a muted hint: "Ask the Model about this Card: a detail, an example, a why." / "Zapytaj Model o tę kartę: o szczegół, przykład, powód.". Bubbles, gap 8, at most 560 wide, padding 8 12: the user's right-aligned, `-color-accent-emphasis` with white 15 px text, radii 14 14 4 14; the Model's left-aligned, `-color-bg-subtle`, `AnswerText` at 15 px, radii 14 14 14 4; a pending reply is a Model bubble "…". Last, the field row (gap 8): a text field (15 px, padding 6 10, prompt "Ask about this Card…" / "Zapytaj o tę kartę…") and an accent send button (`SEND` 18 white, radius 10, padding 6 12), disabled while the field is empty.

### What scrolls, and scrolling to a result

- The answer card, the Mnemonic and the chat (with its field) scroll together; the tab bar, the panel and the navigation row do not.
- Choosing an AI action glides the scroll (`vvalue`, 260 ms, ease-both) to its part: `1` / Ask to the chat at once (and focuses the field); a Follow-up reply to the chat; the Mnemonic to its card; a Condensed answer or a Translation to the top, as its tab opens. The glide brings the whole part into view, or its top when it is taller than the viewport. It happens only when the result lands on the shown Card.

### Icons (Ikonli Material 2 Outlined)

| Use | Icon |
|---|---|
| Ask / Translate / Mnemonic / Condense | `Material2OutlinedAL.FORUM` / `Material2OutlinedMZ.TRANSLATE` / `Material2OutlinedAL.LIGHTBULB` / `Material2OutlinedMZ.SHORT_TEXT` |
| Gear while loading | `Material2OutlinedMZ.SETTINGS` |
| Chevron collapsed / expanded | `Material2OutlinedAL.EXPAND_LESS` / `EXPAND_MORE` |
| Disconnected | `Material2OutlinedAL.CLOUD_OFF` |
| Error / Retry / dismiss | `Material2OutlinedAL.ERROR_OUTLINE` / `Material2OutlinedMZ.REFRESH` / `Material2OutlinedAL.CLOSE` |
| Send a Follow-up | `Material2OutlinedMZ.SEND` |

New icon style classes beside the existing ones: `icon-20`, `icon-muted` (`-color-fg-muted`), `icon-danger` (`-color-danger-fg`).

### At the minimum window size

At 960 x 640 with the panel expanded and the tab bar shown, about 100 px of the answer remain visible; `0` collapses the panel to its 48 px bar. Whether that needs more (an automatic collapse, a smaller question card) stays in the map's fog for the hand test.

### Screenshots

In EN, window 1200 x 760 except the last; the Round zoom was at 120 %.

- Disconnected, collapsed: [light](../assets/ai-disconnected-collapsed-light.png), [dark](../assets/ai-disconnected-collapsed-dark.png)
- Disconnected, expanded: [light](../assets/ai-disconnected-expanded-light.png), [dark](../assets/ai-disconnected-expanded-dark.png)
- Connected, collapsed: [light](../assets/ai-connected-collapsed-light.png), [dark](../assets/ai-connected-collapsed-dark.png)
- Connected: [light](../assets/ai-connected-light.png), [dark](../assets/ai-connected-dark.png)
- Loading (Condense pending): [light](../assets/ai-loading-light.png), [dark](../assets/ai-loading-dark.png)
- Error (Translate failed): [light](../assets/ai-error-light.png), [dark](../assets/ai-error-dark.png)
- Condensed tab: [light](../assets/ai-condensed-light.png), [dark](../assets/ai-condensed-dark.png)
- Translation tab: [light](../assets/ai-translation-light.png), [dark](../assets/ai-translation-dark.png)
- Mnemonic: [light](../assets/ai-mnemonic-light.png), [dark](../assets/ai-mnemonic-dark.png)
- Chat: [light](../assets/ai-chat-light.png), [dark](../assets/ai-chat-dark.png)
- Everything at 960 × 640: [light](../assets/ai-everything-light.png), [dark](../assets/ai-everything-dark.png)
