Type: prototype
Status: ready-for-human
Blocked by: 01

# Look and feel of the shell, home and session setup screens

## Question

What do the app's screens look like? Every AFK ticket builds against the tokens this ticket records.

Build a throwaway JavaFX prototype on branch `prototype/look-and-feel` (never merged) and iterate with the human on:

- The shell: top bar with the back button (`←`), app name, current screen title, the `?` button and the PL and UK flags at the right end. Flags are vector shapes or bundled images: emoji flags render as letters on Windows. The active language is highlighted, the other dimmed.
- Home: three large buttons, each with an icon, a label and a key badge (`1`, `2`, `3`), and one of them disabled (Resume without a previous Session).
- Session setup: the Category and Deck tree with tri-state checkboxes and card counts, which must not read as a file explorer; the right panel with two large mode cards (Review with a shuffle toggle, Quiz with presets 10 / 20 / 50 / All and a number field); the selection summary; the accent Start button.
- The type scale for the Round screen: a long question and a long answer at reading size.
- Candidate bases: AtlantaFX Cupertino Light and Nord Light, each with a few accent colours.

## The answer records

- The design tokens: base theme, palette (background, surface, text, muted text, border, accent, accent hover, danger), font family and sizes, radii, spacing scale, button and badge sizes.
- The icon for each action (Ikonli Material 2 names) and how the flags are drawn.
- A screenshot per screen, saved under `.scratch/ui-skeleton/assets/` and linked from the answer.
