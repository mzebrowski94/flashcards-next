Type: task
Status: resolved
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

## Answer

- `viewmodel` `dev.projectf.viewmodel.shell`: `HomeViewModel(ShellViewModel, SessionSetupViewModel, LibraryChooser, Path startFolder)` exposes the Home texts (bound to the language), the key strings `1`/`2`/`3` and `shortcuts()`, which `App` passes to `shell.declareShortcuts(Screen.HOME, ...)`. `newSession()` asks the chooser with the i18n title `home.chooserTitle`; a chosen folder goes to `SessionSetupViewModel.open(library)`, a cancel stays on Home. `resumeDisabled()` is constantly true and `resumeReason()` says there is no saved Session; the `2` Shortcut does nothing. `exit()` and `3` call the new `ShellViewModel.quit()` (the same action as `Ctrl+Q`). `Esc` is not declared on Home, so it does nothing.
- `LibraryChooser` is the port (`Optional<Path> choose(String title, Path startFolder)`); `ui.fx.FxLibraryChooser` is a `DirectoryChooser` owned by the stage, which sets the start folder only when it exists. `App` passes the user's home (`user.home`) as the start folder.
- `SessionSetupViewModel` is the placeholder for ticket 07: `open(Path library)` keeps the Library path (`libraryPath()`) and opens `Screen.SESSION_SETUP`. `ui.shell.SessionSetupView` shows only that path.
- `ui.shell.HomeView` is the C Split layout: hero name, description and the "Last session" panel on the left; the menu panel with three rows (accent icon 26, label 19 semibold, `KeyBadge`) and separators on the right. The disabled Resume button sits in a `StackPane` that carries its tooltip, since a disabled control gets no mouse events. New style classes in `app.css`: `panel`, `panel-title`, `hero-name`, `hero-sub`, `muted`, `menu-row`, `menu-label`, `icon-26`, `icon-accent`.
- `ShellView` now takes `Map<Screen, Node>` of screen Views from `App`; a screen missing from the map keeps the empty placeholder.
- `ShellViewModel.text(key)` is now package-private so the screen ViewModels in `viewmodel.shell` read the shared bundle with the current language.
- `GLOSSARY.md` has Session.

Facts later tickets depend on:

- The fence rule (`FenceRulesTest`) only lets a class depend on another package's interfaces, records, enums and exceptions, so a screen ViewModel that needs `ShellViewModel` lives in `viewmodel.shell`, and a screen View that uses `KeyBadge` lives in `ui.shell`. Ticket 07 extends `SessionSetupViewModel` and replaces `SessionSetupView` there.
- Ticket 10: make `resumeDisabled` and `resumeReason` follow the stored Session, give the `2` Shortcut its action, fill `lastSessionText`, and pass the parent of the last Library as the chooser's start folder in place of `user.home`. Ticket 07's "Change folder" reuses `LibraryChooser` with the same title.

Next: the folder chooser and the Home layout were never seen on screen (AFK); the human should start the app once and check the Home split, the Resume tooltip on hover and the chooser title. The fence pushes every screen into the `shell` packages; if that package grows too large, a port for texts and navigation (an interface in `viewmodel.shell` that `ShellViewModel` implements) would let screens live in their own packages. The description and "Last session" texts are the prototype's wording.
