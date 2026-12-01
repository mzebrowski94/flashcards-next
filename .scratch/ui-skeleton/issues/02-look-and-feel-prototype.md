Type: prototype
Status: resolved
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

## Answer

The human picked, from the prototype on the local branch `prototype/look-and-feel` (never merged; it runs with `./mvnw -q install -DskipTests -Dcheckstyle.skip -Dspotless.check.skip=true && ./mvnw -q -pl ui exec:exec@run`): **Nord**, **Indigo**, Home **C Split**, Session setup **A Tree**, Round **B Wide cards**, and added a **dark mode**.

### Base theme and colour mode

- AtlantaFX `NordLight` and `NordDark`, set with `Application.setUserAgentStylesheet`. Switching rebinds live, no restart.
- Light and dark mode, switched from the top bar (sun and moon, next to the flags) or `Ctrl+D`. The first start follows the system colour scheme (`Platform.getPreferences().getColorScheme()`); the choice is then remembered in `state.properties` (ticket 10).
- The accent is applied by overriding AtlantaFX looked-up colours on the scene root: `-color-accent-emphasis`, `-color-accent-fg`, `-color-accent-subtle`, `-color-accent-muted`, plus an app variable for the hover.

### Palette (light / dark)

| Token | AtlantaFX variable | Light | Dark |
|---|---|---|---|
| background (content area) | `-color-bg-subtle` | `#eef1f5` | `#3B4252` |
| surface (top bar, panels, cards) | `-color-bg-default` | `#fafafc` | `#2E3440` |
| text | `-color-fg-default` | `#2E3440` | `#ECEFF4` |
| muted text | `-color-fg-muted` | `rgba(76,86,106,0.88)` | `#979fae` |
| border | `-color-border-default` | `#c7ceda` | `rgb(94,102,117)` |
| accent | `-color-accent-emphasis` | `#4f46e5` | `#6366f1` |
| accent hover | app variable | `#4338ca` | `#818cf8` |
| accent text and icons on surface | `-color-accent-fg` | `#4f46e5` | `#818cf8` |
| accent subtle (selected rows and cards, icon tiles) | `-color-accent-subtle`, `-color-accent-muted` | `#eef2ff` | `#3a3f66` |
| danger | `-color-danger-emphasis` (theme value) | `#ac575f` | `#bf616a` |
| text on accent | | white | white |

### Type

Font family Segoe UI, base 15 px. Sizes in px:

| Element | Size and weight |
|---|---|
| App name in the top bar | 17 bold |
| Screen title (top bar, centred) | 16 semibold, muted |
| Home hero name / description | 44 bold / 17 muted |
| Menu row label, Home | 19 semibold |
| Panel title ("Mode", "Categories and decks") | 15 bold, muted |
| Mode card title / description | 18 bold / 15 muted |
| Tree Category / Deck | 16 bold / 15 |
| Count pill, key badge | 12 / 12 bold |
| Selection summary | 15 muted |
| Start button | 18 bold |
| Round question | 24 semibold, left-aligned |
| Round answer | 17, line spacing 3 |
| Code in answers | 15, Cascadia Mono, Consolas, monospace |
| Round position text | 14 muted |

### Radii, spacing, sizes

- Radii: panel 16, mode card 14, accent button 12, icon tile 12, tree row 10, code block 8, flag and mode box 7, key badge 6, pills 999.
- Spacing: screen padding 20 top, 22 sides, 64 bottom in the prototype (room for its bar; 22 without it); panel padding 18; gap between panels 18; gap inside a panel 12 to 14; tree row padding 7 10; menu row padding 14 16.
- Top bar: min height 60, padding 10 18, bottom border; left the back button (icon 22) and the app name, the screen title overlaid in the true centre, right `?` (icon 22) | sun, moon | PL, UK with 1 px dividers between groups.
- Key badge: looks like a key cap: surface background, border 1 1 2 1, padding 1 7, min width 26. On the accent button: white 18 % background, white 35 % border, white text.
- Icon tile: 48 x 48, accent-subtle background, accent icon 24.
- Session setup right panel: 400 wide (min 380); the left panel grows.
- Round column: max width 1000.

### Screens

- **Home (C Split)**: two columns, each at most 440 wide, 56 apart, centred. Left: app name (hero), a one-line description, a "Last session" card (empty-state text until ticket 10). Right: a panel of three menu rows (accent icon 26, label, key badge at the right end) with separators; Resume disabled and dimmed.
- **Session setup (A Tree)**: left panel: the Library row (folder icon, caption "Flashcard folder", the path, "Change folder" with `Ctrl+O` badge, a refresh icon button with `F5` badge), the tree header ("Categories and decks", flat small "Select all" and "Deselect all" with their badges), the tree. The tree has no folder or file icons; Categories are bold, Decks regular, each row ends with a count pill ("24 karty" / "24 cards"); the selected row has a rounded accent-subtle background. Right panel: "Mode", two mode cards (icon tile, title, description, key badge top right; the selected card has a 2 px accent border on accent-subtle), Review with a `ToggleSwitch` "Shuffle" and its icon, Quiz with a pill toggle group 10 / 20 / 50 / All (`Styles.LEFT_PILL`, `CENTER_PILL`, `RIGHT_PILL`), "or" and a number field; then the summary ("Wybrano 3 zestawy · 54 karty") and the full-width accent Start with the `Enter` badge, at the bottom of the panel.
- **Round (B Wide cards)**: a meta row (position "Karta 3 z 20" left, a "Category › Deck" pill right), a thin progress bar (track `-color-border-muted`), the question on its own card, the answer on a card below with a 4 px accent edge on the left (the prototype's border-based edge bends at the rounded corners; draw it as its own shape). Before the reveal, the answer card holds a `Space` badge and "Press to show the answer". The answer card scrolls. A hint row centred at the bottom: `Space` Show answer / Next card, `←` Previous, `Esc` End round.

### Icons (Ikonli Material 2 Outlined)

| Action | Icon |
|---|---|
| Back | `Material2OutlinedAL.ARROW_BACK` |
| Help overlay | `Material2OutlinedAL.HELP_OUTLINE` |
| Light / dark mode | `Material2OutlinedMZ.WB_SUNNY` / `Material2OutlinedAL.BEDTIME` |
| New session / Resume / Exit | `Material2OutlinedAL.ADD_CIRCLE_OUTLINE` / `HISTORY` / `EXIT_TO_APP` |
| Library folder / Rescan | `Material2OutlinedAL.FOLDER_OPEN` / `Material2OutlinedMZ.REFRESH` |
| Review / Quiz | `Material2OutlinedMZ.STYLE` / `Material2OutlinedAL.FACT_CHECK` |
| Shuffle / Start | `Material2OutlinedMZ.SHUFFLE` / `PLAY_ARROW` |
| Round summary, not prototyped: Again / Change materials / Main menu | `Material2OutlinedMZ.REPLAY` / `Material2OutlinedAL.LIBRARY_BOOKS` / `HOME` |

### Flags

Drawn as JavaFX shapes, 27 x 18, clipped to a rounded rectangle (arc 6) with a 1 px inside border `rgba(0,0,0,0.2)`. PL: white top half, `#dc143c` bottom half. UK: `#012169` field, white diagonals 3.6 wide, red `#c8102e` diagonals 1.2 (centred, simplified), white cross 6, red cross 3.6. The active language has a 2 px accent frame (padding 3, radius 7); the other is at 50 % opacity and desaturated. The sun and moon toggle uses the same pattern, its active box on accent-subtle.

### Facts later tickets depend on

- Never call `setStyle` on an Ikonli `FontIcon`: it keeps its icon font in its inline style, and replacing it renders the glyph as an empty box. `setIconSize` loses to the theme stylesheet. Set icon size and colour through style classes in the app stylesheet.
- AtlantaFX Nord draws `ToggleSwitch` with a square knob; the human accepted it.
- Polish counts need three plural forms (1 "karta", 2 to 4 except 12 to 14 "karty", otherwise "kart"; likewise "zestaw", "zestawy", "zestawów"), so counted labels come from the bundles per form.
- ErrorProne requires `@NullMarked` or `@NullUnmarked` on every package (`RequireExplicitNullMarking`).

### Screenshots

Light: [Home](../assets/home-light.png), [Session setup](../assets/session-setup-light.png), [Round, question](../assets/round-question-light.png), [Round, answer](../assets/round-answer-light.png), [Session setup in EN with Quiz](../assets/session-setup-quiz-en-light.png). Dark: [Home](../assets/home-dark.png), [Session setup](../assets/session-setup-dark.png), [Round, question](../assets/round-question-dark.png), [Round, answer](../assets/round-answer-dark.png).
