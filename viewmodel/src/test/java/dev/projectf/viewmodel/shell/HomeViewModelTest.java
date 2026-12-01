package dev.projectf.viewmodel.shell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.projectf.core.library.Library;
import java.nio.file.Path;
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

final class HomeViewModelTest {

  private static final Path HOME = Path.of("home", "user");
  private static final Path LIBRARY = Path.of("home", "user", "notes");

  private final AtomicInteger quits = new AtomicInteger();
  private final ShellViewModel shell =
      new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, quits::incrementAndGet);
  private final SessionSetupViewModel sessionSetup =
      new SessionSetupViewModel(
          shell,
          root -> new Library(root, List.of(), List.of(), List.of()),
          (title, startFolder) -> Optional.empty(),
          Runnable::run,
          Runnable::run,
          new Random(1),
          new RoundViewModel(
              shell, () -> Instant.EPOCH, new RoundSummaryViewModel(shell, () -> Instant.EPOCH)));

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
  void threeQuitsAndEscDoesNothingOnHome() {
    home(new FakeChooser(LIBRARY));

    assertThat(shell.press("Esc", false)).isFalse();
    assertThat(quits.get()).isZero();

    shell.press("3", false);

    assertThat(quits.get()).isEqualTo(1);
  }

  @Test
  void theHighlightStartsOnNewSessionSkipsADisabledResumeAndStopsAtTheEnds() {
    HomeViewModel home = home(new FakeChooser(LIBRARY));
    List<String> highlighted = new ArrayList<>(List.of(highlighted(home)));

    for (String key : List.of("Down", "Down", "Up", "Up")) {
      shell.press(key, false);
      highlighted.add(highlighted(home));
    }

    assertThat(highlighted)
        .extracting(Function.identity())
        .containsExactly("New session", "Exit", "Exit", "New session", "New session");
  }

  @Test
  void enterRunsTheHighlightedChoice() {
    FakeChooser chooser = new FakeChooser(null);
    home(chooser);

    shell.press("Enter", false);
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
            tuple(List.of("3"), "Exit"),
            tuple(List.of("Up", "Down"), "Move the highlight"),
            tuple(List.of("Enter"), "Run the highlighted choice"));
  }

  static String highlighted(HomeViewModel home) {
    return Stream.of(
            Map.entry("New session", home.newSessionHighlighted()),
            Map.entry("Resume session", home.resumeHighlighted()),
            Map.entry("Exit", home.exitHighlighted()))
        .filter(choice -> choice.getValue().get())
        .map(Map.Entry::getKey)
        .collect(Collectors.joining(", "));
  }

  private HomeViewModel home(LibraryChooser chooser) {
    HomeViewModel home = new HomeViewModel(shell, sessionSetup, chooser, HOME);
    shell.declareShortcuts(Screen.HOME, home.shortcuts());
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
