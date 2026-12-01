Type: task
Status: resolved
Blocked by: 01, 02

# App shell: window, top bar, screen navigation and PL/EN

## Question

Build the frame every screen lives in.

- **Window**: opens at 1200×760, capped at 85% of the primary screen's visual bounds, centred, not maximised; minimum 960×640. The user can maximise it.
- **Theme**: AtlantaFX Nord Light and Nord Dark and the tokens from the answer of [Look and feel of the shell, home and session setup screens](02-look-and-feel-prototype.md), the tokens as looked-up colours and variables in one app stylesheet.
- **Top bar**: left the back button (hidden on Home, same action as `Esc` on the screen) and the app name ("Fiszki" / "Flashcards"); centre the current screen's title; right the `?` button (wired in ticket 04), the light/dark toggle and the PL and UK flags as the prototype decided. Clicking a flag switches the language live; clicking the sun or the moon switches the colour mode live.
- **Navigation**: one window, screens swapped in the content area below the bar, driven from the ViewModel layer. Home is a placeholder until ticket 05.
- **i18n**: PL and EN resource bundles; the current language is a ViewModel property the Views bind to, so the open screen rebinds without a restart. First start: Polish when the system locale's language is `pl`, English otherwise. `Ctrl+L` toggles it. Persisting the choice is ticket 10.
- **Colour mode**: light or dark, a ViewModel property; the View swaps the user-agent stylesheet and the accent values. First start: the system colour scheme (`Platform.getPreferences().getColorScheme()`, read in `ui` behind a port). `Ctrl+D` toggles it. Persisting the choice is ticket 10.
- The existing `MainView` and `MainViewModel` give way to this; read their history first.

## Done when

- ViewModel tests show: switching language changes the title and the bar's texts; the back button is hidden on Home and shown on another screen; going back returns to the previous screen; the first colour mode follows the reported system scheme and toggling switches it.
- `CLAUDE.md` "Done" holds.

## Answer

- `viewmodel` package `dev.projectf.viewmodel.shell`: `ShellViewModel(Locale systemLocale, SystemColourScheme)` holds the current `Screen` (`HOME`, `SESSION_SETUP`, `ROUND`) with a back history, the `Language` (`POLISH`, `ENGLISH`) and the `ColourMode` (`LIGHT`, `DARK`). `open(Screen)` pushes the current screen (opening `HOME` clears the history); `back()` pops, or returns to Home. `backVisible()` is true everywhere but Home. Texts are `ObservableStringValue`s bound to the language: `appName()`, `screenTitle()` and the bar's tooltips.
- Resource bundles: `viewmodel/src/main/resources/dev/projectf/viewmodel/messages_pl.properties` and `messages_en.properties` (base name `dev.projectf.viewmodel.messages`, read with the no-fallback control so a Polish system locale never leaks into English). Later screens add their keys there.
- `SystemColourScheme` is the port; `ui.fx.FxSystemColourScheme` reads `Platform.getPreferences().getColorScheme()`.
- `ui` package `dev.projectf.ui.shell`: `ShellView` is the top bar over a content area whose node is bound to the current screen; every screen is an empty placeholder pane until its own ticket. Flags and the sun and moon are `ChoiceToggle`s: a `ToggleButton` whose `selected` is bound to the ViewModel and whose press asks the ViewModel to choose it. The `?` button has no action yet (ticket 04).
- `ui/src/main/resources/dev/projectf/ui/app.css` holds the tokens: light values on `.root`, dark values on `.root:dark`, plus `-app-accent-hover` and `-app-fg-on-accent`. `App` subscribes to the colour mode, swaps `NordLight`/`NordDark` and sets the root's `:dark` pseudo-class; it installs `Shortcut+L` and `Shortcut+D` as scene accelerators, sizes the window (1200×760 capped at 85 % of the visual bounds, min 960×640) and binds the window title to the app name.
- `MainView` and `MainViewModel` are gone. `core`'s `AppInfoSource` is no longer used by the app; the version no longer appears in the window title.

Facts later tickets depend on:

- Views may not call `addListener` or `subscribe` (`UiRulesTest`), so a reaction that is not a binding (the user-agent stylesheet, a pseudo-class) lives in `App`. A state shown on a control goes through a bound property, as in `ChoiceToggle`.
- Comments (`///` included) are only allowed on interfaces (Checkstyle `noComments`).
- ErrorProne rejects `Locale.of`; use `Locale.forLanguageTag`.
- A screen's View replaces its placeholder in the `EnumMap` inside `ShellView`'s constructor; passing the screen Views in from `App` is the natural next step once ticket 05 builds Home.

Next: ticket 04 will want the `Ctrl+L` and `Ctrl+D` accelerators moved out of `App` into its global shortcut list. Whether the app version should appear somewhere (window title or an About line) is a product question; `core.appinfo` is now unused by `ui`.
