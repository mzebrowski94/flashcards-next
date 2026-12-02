Type: task
Status: resolved
Blocked by: 15

# A subtle Highlight ring that does not move the layout

## Question

The human tried the keyboard Highlight of [Arrow keys between menu choices](14-arrow-keys-between-choices.md) and [Session setup by keyboard: Space in the tree, arrows between panels](15-session-setup-by-keyboard.md) and reports two bugs:

- **No visible Highlight on Home and in the Session setup mode panel.** While the arrows move, the user cannot tell which choice is highlighted.
- **The mode panel jumps.** Moving the Highlight with the arrows in Session setup changes the size of the elements in the right panel, so the layout shifts. It must stay still.

A headless render of the screens (2026-12-02, light mode, a temporary `Scene.snapshot` test that was not kept) showed the causes:

- On Home (`.button.menu-row`) and on the mode headers (`.button.mode-header`) the `:highlighted` border resolves to `0x00000000`: the rules that set `-fx-border-color: transparent` on those buttons win over `.button:highlighted` in `app.css`. On the Round summary and the end-round confirmation the ring shows.
- The ring is a `-fx-border-width: 2` with `-fx-border-insets: -4`. A `Region`'s border widths add to its insets whatever the border insets are, so a highlighted node's content gets 2px less room. On the Review mode header that rewraps the description label and shrinks the whole Review card (the description is cut to "All selected cards, one after ..." and the Shuffle row moves up); the Shuffle row and the Quiz count field shift by 2px.
- The JavaFX keyboard focus is elsewhere: on Home it sits on the top bar's help button, on the Round on the back button. Neither shows a focus ring today, so the Highlight is the only indicator.

The human chose to keep the ViewModel `Highlight` (over moving to native JavaFX focus with `:focus-visible`, which would reverse tickets 14 and 15) and to draw it the way JavaFX's own themes draw a focus ring:

- Draw `:highlighted` as extra **background layers** with negative `-fx-background-insets` (as Modena and AtlantaFX draw `:focused`), or another means that adds nothing to a node's insets, never as a border. Highlighting a choice must not change any node's size or position.
- **Very subtle**, so it does not clutter the view: for example a 1px ring in a muted tint of the accent. It must still be visible in light and dark mode on every place that has a Highlight: the Home menu rows, the mode panel (both mode headers, the Shuffle row, the Quiz count field, Start), the end-round confirmation buttons and the Round summary buttons. One style for all of them.
- **One indicator at a time.** In Session setup, when the keys are in the mode panel, the tree's selected row must not look as current as the highlighted choice (for example: the row's accent background only while the tree has the focus, a fainter one otherwise). In the tree, the row the arrows move to is the indicator, as now.
- The ring must not be clipped (the Resume row sits in a `StackPane` for its tooltip; the mode headers sit inside the mode cards).

## Done when

- A headless TestFX test in `AppTest` (the only class on the TestFX allowlist) moves the Highlight with the arrows on Home and in the mode panel and shows that the highlighted node's computed ring is not transparent and that no node in the mode panel changes its layout bounds.
- `CLAUDE.md` "Done" holds.

## Answer

- `app.css` draws `:highlighted` as two background layers in front of the node's own: a 1px ring `-app-highlight-ring` (accent at 50 % in light, `#818cf8` at 60 % in dark) at insets `-3`, then a gap in `-app-surface` at `-2`. No border, so no node's insets or size change. The rules sit at the end of `app.css`, so they win over the equally specific state rules above them (the cause of the transparent ring on Home and the mode headers).
- Each highlightable kind repeats its own layers after the two, per state: `.button.menu-row`, `.button.mode-header` and `.shuffle-row`, `.button.start`, `.text-field` (AtlantaFX `-color-input-*`), and `.button.key-button` (AtlantaFX `-color-button-*` for normal, hover, focused, hover+focused, armed). `KeyButton` now carries the `key-button` style class. A new highlightable kind needs its own rule.
- `-app-surface` is the colour a node sits on, a looked-up colour inherited down the tree: `-color-bg-default` at the root, `.panel`, `.overlay-panel` and `.mode-card`; `-color-bg-subtle` on `.content`; `-color-accent-subtle` on the chosen mode card (its inline style). A new container with another background sets it too, or the gap shows as a frame.
- The tree's selected row is `-color-accent-subtle` only while the tree has the focus, `-color-bg-subtle` otherwise.
- `AppTest.theHighlightShowsARingOnHomeAndInTheModePanelWithoutMovingAnything` checks the first background layer of each highlighted node on Home and in the mode panel (outside the node, not transparent) and that every `Region` in the mode panel keeps its scene bounds. With the old `-fx-border-insets: -4` ring on the mode header it fails.

Next: the ring was checked headless only through its computed background, not by eye; the human judges whether 1px at that tint is visible enough in both modes.
