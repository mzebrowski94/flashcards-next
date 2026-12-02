Type: prototype
Status: ready-for-human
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
