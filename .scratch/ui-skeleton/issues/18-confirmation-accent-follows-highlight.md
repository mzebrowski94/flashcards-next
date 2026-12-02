Type: task
Status: ready-for-agent
Blocked by: 17

# End-round confirmation: the accent follows the Highlight

## Question

On the Round, `Esc` asks "End this round?" with Cancel and End round. `Left` / `Right` move the Highlight between them ([Arrow keys between menu choices](14-arrow-keys-between-choices.md)), but End round keeps its filled accent style (`Styles.ACCENT` in `RoundView.confirmation`). After `Left` the ring sits on Cancel while End round still looks like the chosen button. The human: the default option stays highlighted in the background and does not match the indicator of the current choice.

- The filled accent style goes with the Highlight: whichever button is highlighted looks like the primary one, the other looks like a plain button. On opening, the Highlight is on End round, so the dialog looks as it does today.
- The ring from [A subtle Highlight ring that does not move the layout](17-subtle-highlight-ring.md) stays on the highlighted button. Swapping the style must not move or resize either button.
- Look at the other Highlight places with the same eye: on the Round summary, is a button styled as the default while the Highlight can leave it? Fix it the same way, or say in `Next:` why it differs.
- The key badges stay as they are (`Esc` on Cancel, `Enter` on End round); `Enter` runs the highlighted choice, as now.

## Done when

- A ViewModel test shows that after `Left` the confirmation says Cancel is the choice `Enter` runs, and after `Right` End round, if the View needs a new observable for the accent; otherwise the existing `cancelHighlighted()` / `endHighlighted()` tests cover it and no new test is added.
- `CLAUDE.md` "Done" holds.
