package dev.projectf.viewmodel.shell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.projectf.core.library.CardFormat;
import dev.projectf.core.library.DemoLibrary;
import dev.projectf.core.library.LibraryScanner;
import dev.projectf.core.model.Model;
import dev.projectf.core.model.ModelConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class HomeViewModelTest {

  private static final Path HOME = Path.of("home", "user");
  private static final Path LIBRARY = Path.of("home", "user", "notes");

  @TempDir Path folders;

  private final AtomicInteger quits = new AtomicInteger();
  private @Nullable Path changedFolder;
  private final ShellViewModel shell =
      new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, quits::incrementAndGet);
  private final AiPanelViewModel ai =
      new AiPanelViewModel(
          shell,
          Model.none(),
          Model.mock(Duration.ZERO),
          Runnable::run,
          Runnable::run,
          () -> Instant.EPOCH);
  private final SessionSetupViewModel sessionSetup =
      new SessionSetupViewModel(
          shell,
          LibraryScanner.fileTree(CardFormat.provisional(), Locale.ENGLISH),
          (title, startFolder) -> Optional.ofNullable(changedFolder),
          Runnable::run,
          Runnable::run,
          new Random(1),
          new RoundViewModel(
              shell,
              () -> Instant.EPOCH,
              new RoundSummaryViewModel(shell, () -> Instant.EPOCH),
              ai));

  @Test
  void aBrokenModelConfigurationShowsAToastOnHomeUntilDismissed() {
    HomeViewModel home = home(new FakeChooser(null));
    List<Toast> seen = new ArrayList<>();
    seen.add(toast(home));

    home.warnModelConfig("config.properties: Unknown key model.provder");
    seen.add(toast(home));
    shell.press("Ctrl+L", false);
    seen.add(toast(home));
    home.dismissModelConfigWarning();
    seen.add(toast(home));

    assertThat(seen)
        .extracting(Toast::shown, Toast::title, Toast::problem)
        .containsExactly(
            tuple(false, "The Model is not configured properly", ""),
            tuple(
                true,
                "The Model is not configured properly",
                "config.properties: Unknown key model.provder"),
            tuple(
                true,
                "Model nie jest poprawnie skonfigurowany",
                "config.properties: Unknown key model.provder"),
            tuple(false, "Model nie jest poprawnie skonfigurowany", ""));
  }

  @Test
  void aMissingAnthropicKeyNamesItsVariableOnTheToastInTheUiLanguage() {
    HomeViewModel home = home(new FakeChooser(null));
    List<Toast> seen = new ArrayList<>();

    home.warnMissingKey(ModelConfig.Provider.ANTHROPIC);
    seen.add(toast(home));
    shell.press("Ctrl+L", false);
    seen.add(toast(home));

    assertThat(seen)
        .extracting(Toast::shown, Toast::problem)
        .containsExactly(
            tuple(
                true,
                "No key for Anthropic: save one in Settings or set FLASHCARDS_ANTHROPIC_API_KEY"),
            tuple(
                true,
                "Brak klucza dla Anthropic: zapisz go w Ustawieniach albo ustaw"
                    + " FLASHCARDS_ANTHROPIC_API_KEY"));
  }

  private record Toast(boolean shown, String title, String problem) {}

  private static Toast toast(HomeViewModel home) {
    return new Toast(
        home.modelConfigWarningShown().get(),
        home.modelConfigWarningTitle().get(),
        home.modelConfigProblem().get());
  }

  @Test
  void cancellingTheChooserStaysOnHome() {
    FakeChooser chooser = new FakeChooser(null);
    home(chooser);

    shell.press("1", false);

    assertThat(chooser.asked)
        .extracting(Request::title, Request::startFolder)
        .containsExactly(tuple("Choose a flashcard folder", HOME));
    assertThat(shell.screenTitle().get()).isEqualTo("Home");
    assertThat(shell.backVisible().get()).isFalse();
  }

  @Test
  void choosingAFolderShowsSessionSetupForIt() {
    home(new FakeChooser(LIBRARY));

    shell.press("1", false);

    assertThat(shell.screenTitle().get()).isEqualTo("New session");
    assertThat(sessionSetup.libraryPath().get()).isEqualTo(LIBRARY.toString());
    assertThat(shell.backVisible().get()).isTrue();
  }

  @Test
  void theChooserTitleFollowsTheLanguage() {
    FakeChooser chooser = new FakeChooser(null);
    HomeViewModel home = home(chooser);
    shell.toggleLanguage();

    home.newSession();

    assertThat(chooser.asked)
        .extracting(Request::title)
        .containsExactly("Wybierz folder z fiszkami");
  }

  @Test
  void resumeIsDisabledWithItsReason() {
    HomeViewModel home = home(new FakeChooser(LIBRARY));

    assertThat(home.resumeDisabled().get()).isTrue();
    assertThat(home.resumeReason().get()).isEqualTo("No saved session yet");

    shell.press("2", false);

    assertThat(shell.screenTitle().get()).isEqualTo("Home");

    shell.toggleLanguage();

    assertThat(home.resumeReason().get()).isEqualTo("Brak zapisanej sesji");
  }

  @Test
  void fiveQuitsAndEscDoesNothingOnHome() {
    home(new FakeChooser(LIBRARY));

    assertThat(shell.press("Esc", false)).isFalse();
    assertThat(quits.get()).isZero();

    shell.press("5", false);

    assertThat(quits.get()).isEqualTo(1);
  }

  @Test
  void theHighlightStartsOnNewSessionSkipsADisabledResumeAndStopsAtTheEnds() {
    HomeViewModel home = home(new FakeChooser(LIBRARY));
    List<String> highlighted = new ArrayList<>(List.of(highlighted(home)));

    for (String key : List.of("Down", "Down", "Down", "Down", "Up", "Up", "Up", "Up")) {
      shell.press(key, false);
      highlighted.add(highlighted(home));
    }

    assertThat(highlighted)
        .extracting(Function.identity())
        .containsExactly(
            "New session",
            "Demo session",
            "Settings",
            "Exit",
            "Exit",
            "Settings",
            "Demo session",
            "New session",
            "New session");
  }

  @Test
  void enterRunsTheHighlightedChoice() {
    FakeChooser chooser = new FakeChooser(null);
    home(chooser);

    shell.press("Enter", false);
    shell.press("Down", false);
    shell.press("Down", false);
    shell.press("Down", false);
    shell.press("Enter", false);

    assertThat(chooser.asked)
        .extracting(Request::title)
        .containsExactly("Choose a flashcard folder");
    assertThat(quits.get()).isEqualTo(1);
  }

  @Test
  void theHighlightIsBackOnNewSessionWhenHomeOpensAgain() {
    HomeViewModel home = home(new FakeChooser(LIBRARY));
    shell.press("Down", false);

    shell.open(Screen.SESSION_SETUP);
    shell.open(Screen.HOME);

    assertThat(highlighted(home)).isEqualTo("New session");
  }

  @Test
  void theOverlayListsTheHomeShortcuts() {
    home(new FakeChooser(LIBRARY));

    assertThat(shell.overlayHints().getValue())
        .extracting(ShortcutHint::keys, ShortcutHint::label)
        .endsWith(
            tuple(List.of("1"), "New session"),
            tuple(List.of("2"), "Resume session"),
            tuple(List.of("3"), "Demo session – AI features"),
            tuple(List.of("4"), "Settings"),
            tuple(List.of("5"), "Exit"),
            tuple(List.of("Up", "Down"), "Move the highlight"),
            tuple(List.of("Enter"), "Run the highlighted choice"));
  }

  @Test
  void theDemoSessionOpensSessionSetupWithEveryDemoCardSelectedSoEnterStartsAReview() {
    home(new FakeChooser(LIBRARY));
    sessionSetup.chooseQuiz();

    shell.press("3", false);

    assertThat(shell.screenTitle().get()).isEqualTo("New session");
    assertThat(sessionSetup.tree().getValue())
        .extracting(
            TreeRowViewModel::name, row -> row.checked().get(), row -> row.countText().get())
        .containsExactly(tuple("Best Practices", true, "5 cards"), tuple("Java", true, "5 cards"));
    assertThat(sessionSetup.summary().get()).isEqualTo("2 decks selected · 10 cards");
    assertThat(sessionSetup.reviewChosen().get()).isTrue();

    shell.press("Enter", false);

    assertThat(shell.screenTitle().get()).isEqualTo("Review");
    assertThat(ai.connected().get()).isTrue();
  }

  @Test
  void theLibraryRowNamesTheDemoInEitherLanguageUntilChangeFolderLeavesIt() {
    home(new FakeChooser(LIBRARY));
    shell.press("3", false);

    assertThat(sessionSetup.libraryPath().get()).isEqualTo("Demo – AI features");

    shell.toggleLanguage();

    assertThat(sessionSetup.libraryPath().get()).isEqualTo("Demo – funkcje AI");

    changedFolder = LIBRARY;
    shell.press("Ctrl+O", false);

    assertThat(sessionSetup.libraryPath().get()).isEqualTo(LIBRARY.toString());
  }

  @Test
  void resumeStillOffersTheEarlierSessionAfterADemoSessionWasStarted() throws IOException {
    Path notes = Files.createDirectory(folders.resolve("notes"));
    Files.writeString(notes.resolve("Java.md"), "1. **What is a record?**\n\nA data carrier.\n");
    HomeViewModel home = home(new FakeChooser(notes));
    shell.press("1", false);
    shell.press("Ctrl+A", false);
    shell.press("Enter", false);
    shell.open(Screen.HOME);

    shell.press("3", false);
    shell.press("Enter", false);
    shell.open(Screen.HOME);

    assertThat(home.lastSessionText().get()).isEqualTo("notes · Review\n" + notes);

    shell.press("2", false);

    assertThat(sessionSetup.libraryPath().get()).isEqualTo(notes.toString());
    assertThat(sessionSetup.summary().get()).isEqualTo("1 deck selected · 1 card");
  }

  static String highlighted(HomeViewModel home) {
    return Stream.of(
            Map.entry("New session", home.newSessionHighlighted()),
            Map.entry("Resume session", home.resumeHighlighted()),
            Map.entry("Demo session", home.demoHighlighted()),
            Map.entry("Settings", home.settingsHighlighted()),
            Map.entry("Exit", home.exitHighlighted()))
        .filter(choice -> choice.getValue().get())
        .map(Map.Entry::getKey)
        .collect(Collectors.joining(", "));
  }

  private HomeViewModel home(LibraryChooser chooser) {
    HomeViewModel home =
        new HomeViewModel(shell, sessionSetup, chooser, HOME, DemoLibrary.bundled());
    shell.declareShortcuts(Screen.HOME, home.shortcuts());
    shell.declareShortcuts(Screen.SESSION_SETUP, sessionSetup.shortcuts());
    return home;
  }

  private record Request(String title, Path startFolder) {}

  private static final class FakeChooser implements LibraryChooser {

    private final @Nullable Path answer;
    private final List<Request> asked = new ArrayList<>();

    FakeChooser(@Nullable Path answer) {
      this.answer = answer;
    }

    @Override
    public Optional<Path> choose(String title, Path startFolder) {
      asked.add(new Request(title, startFolder));
      return Optional.ofNullable(answer);
    }
  }
}
