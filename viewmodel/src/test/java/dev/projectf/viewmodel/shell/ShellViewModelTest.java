package dev.projectf.viewmodel.shell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableStringValue;
import javafx.beans.value.ObservableValue;
import org.junit.jupiter.api.Test;

final class ShellViewModelTest {

  private static final Locale POLISH = Locale.forLanguageTag("pl-PL");

  @Test
  void switchingTheLanguageChangesTheTitleAndTheBarTexts() {
    ShellViewModel viewModel = new ShellViewModel(POLISH, () -> ColourMode.LIGHT, () -> {});

    assertThat(barTexts(viewModel))
        .extracting(ObservableStringValue::get)
        .containsExactly("Fiszki", "Menu główne", "Tryb jasny", "Tryb ciemny");

    viewModel.toggleLanguage();

    assertThat(barTexts(viewModel))
        .extracting(ObservableStringValue::get)
        .containsExactly("Flashcards", "Home", "Light mode", "Dark mode");

    viewModel.selectLanguage(Language.POLISH);

    assertThat(barTexts(viewModel))
        .extracting(ObservableStringValue::get)
        .containsExactly("Fiszki", "Menu główne", "Tryb jasny", "Tryb ciemny");
  }

  @Test
  void anOpenTitleFollowsTheLanguageWithoutBeingAskedAgain() {
    ShellViewModel viewModel = new ShellViewModel(POLISH, () -> ColourMode.LIGHT, () -> {});
    ObservableStringValue title = viewModel.screenTitle();
    viewModel.open(Screen.SESSION_SETUP);

    viewModel.selectLanguage(Language.ENGLISH);

    assertThat(title.get()).isEqualTo("New session");
  }

  @Test
  void theFirstLanguageIsPolishOnlyForAPolishSystemLocale() {
    assertThat(List.of(POLISH, Locale.forLanguageTag("pl"), Locale.GERMANY, Locale.US))
        .extracting(
            locale -> new ShellViewModel(locale, () -> ColourMode.LIGHT, () -> {}).appName().get())
        .containsExactly("Fiszki", "Fiszki", "Flashcards", "Flashcards");
  }

  @Test
  void theBackButtonIsHiddenOnHomeAndShownOnAnotherScreen() {
    ShellViewModel viewModel = new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, () -> {});
    ObservableBooleanValue backVisible = viewModel.backVisible();

    assertThat(backVisible.get()).isFalse();

    viewModel.open(Screen.SESSION_SETUP);

    assertThat(backVisible.get()).isTrue();
  }

  @Test
  void goingBackReturnsToThePreviousScreen() {
    ShellViewModel viewModel = new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, () -> {});
    ObservableStringValue title = viewModel.screenTitle();
    ObservableBooleanValue backVisible = viewModel.backVisible();
    viewModel.open(Screen.SESSION_SETUP);
    viewModel.open(Screen.ROUND);

    viewModel.back();

    assertThat(title.get()).isEqualTo("New session");
    assertThat(backVisible.get()).isTrue();

    viewModel.back();

    assertThat(title.get()).isEqualTo("Home");
    assertThat(backVisible.get()).isFalse();
  }

  @Test
  void openingHomeLeavesNothingToGoBackTo() {
    ShellViewModel viewModel = new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, () -> {});
    viewModel.open(Screen.SESSION_SETUP);
    viewModel.open(Screen.HOME);
    viewModel.open(Screen.ROUND);

    viewModel.back();

    assertThat(viewModel.screenTitle().get()).isEqualTo("Home");
  }

  @Test
  void theFirstColourModeFollowsTheSystemSchemeAndTogglingSwitchesIt() {
    ShellViewModel dark = new ShellViewModel(Locale.ENGLISH, () -> ColourMode.DARK, () -> {});
    ShellViewModel light = new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, () -> {});

    assertThat(dark.colourModeProperty().get()).isEqualTo(ColourMode.DARK);
    assertThat(light.colourModeProperty().get()).isEqualTo(ColourMode.LIGHT);

    dark.toggleColourMode();
    light.toggleColourMode();

    assertThat(dark.colourModeProperty().get()).isEqualTo(ColourMode.LIGHT);
    assertThat(light.colourModeProperty().get()).isEqualTo(ColourMode.DARK);
  }

  @Test
  void theOverlayListsTheGlobalShortcutsAndTheCurrentScreensInTheCurrentLanguage() {
    ShellViewModel viewModel = new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, () -> {});
    viewModel.declareShortcuts(
        Screen.SESSION_SETUP, List.of(new Shortcut(List.of("Esc"), "shell.back", viewModel::back)));
    ObservableValue<List<ShortcutHint>> hints = viewModel.overlayHints();

    assertThat(hints.getValue())
        .extracting(ShortcutHint::label)
        .containsExactly(
            "Keyboard shortcuts",
            "Switch the language",
            "Switch light or dark mode",
            "Open Settings",
            "Quit");

    viewModel.open(Screen.SESSION_SETUP);

    assertThat(hints.getValue())
        .extracting(ShortcutHint::keys, ShortcutHint::label)
        .containsExactly(
            tuple(List.of("F1", "?"), "Keyboard shortcuts"),
            tuple(List.of("Ctrl+L"), "Switch the language"),
            tuple(List.of("Ctrl+D"), "Switch light or dark mode"),
            tuple(List.of("Ctrl+,"), "Open Settings"),
            tuple(List.of("Ctrl+Q"), "Quit"),
            tuple(List.of("Esc"), "Back"));

    viewModel.toggleLanguage();

    assertThat(hints.getValue())
        .extracting(ShortcutHint::label)
        .containsExactly(
            "Skróty klawiszowe",
            "Przełącz język",
            "Przełącz tryb jasny lub ciemny",
            "Otwórz ustawienia",
            "Zakończ",
            "Wstecz");
  }

  @Test
  void aScreenShortcutFiresOnlyOnItsOwnScreen() {
    ShellViewModel viewModel = new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, () -> {});
    viewModel.declareShortcuts(
        Screen.SESSION_SETUP, List.of(new Shortcut(List.of("Esc"), "shell.back", viewModel::back)));
    viewModel.open(Screen.SESSION_SETUP);
    viewModel.open(Screen.ROUND);

    assertThat(viewModel.press("Esc", false)).isFalse();
    assertThat(viewModel.screenTitle().get()).isEqualTo("Round");

    viewModel.back();

    assertThat(viewModel.press("Esc", false)).isTrue();
    assertThat(viewModel.screenTitle().get()).isEqualTo("Home");
  }

  @Test
  void aPlainKeyShortcutIsIgnoredWhileATextFieldHasFocus() {
    ShellViewModel viewModel = new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, () -> {});
    viewModel.declareShortcuts(
        Screen.HOME,
        List.of(
            new Shortcut(
                List.of("1"),
                "screen.sessionSetup.title",
                () -> viewModel.open(Screen.SESSION_SETUP))));

    assertThat(viewModel.press("1", true)).isFalse();
    assertThat(viewModel.press("?", true)).isFalse();
    assertThat(viewModel.screenTitle().get()).isEqualTo("Home");
    assertThat(viewModel.overlayVisible().get()).isFalse();

    assertThat(viewModel.press("Ctrl+L", true)).isTrue();
    assertThat(viewModel.screenTitle().get()).isEqualTo("Menu główne");

    assertThat(viewModel.press("1", false)).isTrue();
    assertThat(viewModel.screenTitle().get()).isEqualTo("Nowa sesja");
  }

  @Test
  void theOverlayOpensWithF1OrTheQuestionMarkAndClosesWithEscF1OrTheQuestionMark() {
    ShellViewModel viewModel = new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, () -> {});
    viewModel.declareShortcuts(
        Screen.SESSION_SETUP, List.of(new Shortcut(List.of("Esc"), "shell.back", viewModel::back)));
    viewModel.open(Screen.SESSION_SETUP);
    ObservableBooleanValue overlayVisible = viewModel.overlayVisible();

    viewModel.press("F1", false);

    assertThat(overlayVisible.get()).isTrue();

    viewModel.press("F1", false);

    assertThat(overlayVisible.get()).isFalse();

    viewModel.press("?", false);
    viewModel.press("?", false);

    assertThat(overlayVisible.get()).isFalse();

    viewModel.press("F1", false);
    viewModel.press("Esc", false);

    assertThat(overlayVisible.get()).isFalse();
    assertThat(viewModel.screenTitle().get()).isEqualTo("New session");

    viewModel.press("?", false);
    viewModel.toggleLanguage();

    assertThat(overlayVisible.get()).isTrue();
    assertThat(viewModel.press("Esc", false)).isTrue();
    assertThat(viewModel.screenTitle().get()).isEqualTo("Nowa sesja");
  }

  @Test
  void whileTheOverlayIsOpenScreenShortcutsDoNotFireButGlobalOnesDo() {
    ShellViewModel viewModel = new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, () -> {});
    viewModel.declareShortcuts(
        Screen.HOME,
        List.of(
            new Shortcut(
                List.of("1"),
                "screen.sessionSetup.title",
                () -> viewModel.open(Screen.SESSION_SETUP))));
    viewModel.openOverlay();

    assertThat(viewModel.press("1", false)).isTrue();
    assertThat(viewModel.screenTitle().get()).isEqualTo("Home");

    viewModel.press("Ctrl+L", false);

    assertThat(viewModel.screenTitle().get()).isEqualTo("Menu główne");
    assertThat(viewModel.overlayVisible().get()).isTrue();

    viewModel.closeOverlay();

    assertThat(viewModel.overlayVisible().get()).isFalse();
  }

  @Test
  void ctrlQQuitsFromAnyScreen() {
    AtomicInteger quits = new AtomicInteger();
    ShellViewModel viewModel =
        new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, quits::incrementAndGet);

    for (Screen screen : Screen.values()) {
      viewModel.open(screen);
      viewModel.press("Ctrl+Q", false);
    }

    assertThat(quits.get()).isEqualTo(Screen.values().length);
  }

  private static List<ObservableStringValue> barTexts(ShellViewModel viewModel) {
    return List.of(
        viewModel.appName(),
        viewModel.screenTitle(),
        viewModel.lightModeText(),
        viewModel.darkModeText());
  }
}
