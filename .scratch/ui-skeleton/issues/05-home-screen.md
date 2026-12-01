Type: task
Status: ready-for-agent
Blocked by: 04

# Home screen

## Question

Build the Home screen per the prototype (layout "C Split"): the app name, a one-line description and a "Last session" card on the left; on the right a panel with three menu rows, each with an icon, a label and a key badge. Until ticket 10 the card shows that there is no saved Session.

- **New session** (`1`): opens the system folder chooser (i18n title) behind a port, so the ViewModel is testable. It starts in the parent of the last Library once ticket 10 knows it, the user's home until then. Cancel stays on Home; a chosen folder opens Session setup for that Library (a placeholder screen until ticket 07).
- **Resume session** (`2`): disabled, with a tooltip saying there is no previous Session, until ticket 10 wires it.
- **Exit** (`3`, also `Ctrl+Q`): closes the app. `Esc` does nothing on Home.

## Done when

- ViewModel tests show: cancelling the chooser stays on Home; choosing a folder shows Session setup for it; Resume is disabled with its reason.
- `CLAUDE.md` "Done" holds.
