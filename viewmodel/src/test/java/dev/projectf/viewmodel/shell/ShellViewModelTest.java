package dev.projectf.viewmodel.shell;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Locale;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableStringValue;
import org.junit.jupiter.api.Test;

final class ShellViewModelTest {

  private static final Locale POLISH = Locale.forLanguageTag("pl-PL");

  @Test
  void switchingTheLanguageChangesTheTitleAndTheBarTexts() {
    ShellViewModel viewModel = new ShellViewModel(POLISH, () -> ColourMode.LIGHT);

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
    ShellViewModel viewModel = new ShellViewModel(POLISH, () -> ColourMode.LIGHT);
    ObservableStringValue title = viewModel.screenTitle();
    viewModel.open(Screen.SESSION_SETUP);

    viewModel.selectLanguage(Language.ENGLISH);

    assertThat(title.get()).isEqualTo("New session");
  }

  @Test
  void theFirstLanguageIsPolishOnlyForAPolishSystemLocale() {
    assertThat(List.of(POLISH, Locale.forLanguageTag("pl"), Locale.GERMANY, Locale.US))
        .extracting(locale -> new ShellViewModel(locale, () -> ColourMode.LIGHT).appName().get())
        .containsExactly("Fiszki", "Fiszki", "Flashcards", "Flashcards");
  }

  @Test
  void theBackButtonIsHiddenOnHomeAndShownOnAnotherScreen() {
    ShellViewModel viewModel = new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT);
    ObservableBooleanValue backVisible = viewModel.backVisible();

    assertThat(backVisible.get()).isFalse();

    viewModel.open(Screen.SESSION_SETUP);

    assertThat(backVisible.get()).isTrue();
  }

  @Test
  void goingBackReturnsToThePreviousScreen() {
    ShellViewModel viewModel = new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT);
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
    ShellViewModel viewModel = new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT);
    viewModel.open(Screen.SESSION_SETUP);
    viewModel.open(Screen.HOME);
    viewModel.open(Screen.ROUND);

    viewModel.back();

    assertThat(viewModel.screenTitle().get()).isEqualTo("Home");
  }

  @Test
  void theFirstColourModeFollowsTheSystemSchemeAndTogglingSwitchesIt() {
    ShellViewModel dark = new ShellViewModel(Locale.ENGLISH, () -> ColourMode.DARK);
    ShellViewModel light = new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT);

    assertThat(dark.colourModeProperty().get()).isEqualTo(ColourMode.DARK);
    assertThat(light.colourModeProperty().get()).isEqualTo(ColourMode.LIGHT);

    dark.toggleColourMode();
    light.toggleColourMode();

    assertThat(dark.colourModeProperty().get()).isEqualTo(ColourMode.LIGHT);
    assertThat(light.colourModeProperty().get()).isEqualTo(ColourMode.DARK);
  }

  private static List<ObservableStringValue> barTexts(ShellViewModel viewModel) {
    return List.of(
        viewModel.appName(),
        viewModel.screenTitle(),
        viewModel.lightModeText(),
        viewModel.darkModeText());
  }
}
