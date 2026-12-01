package dev.projectf.viewmodel.shell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.projectf.core.library.Library;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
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
  void theOverlayListsTheHomeShortcuts() {
    home(new FakeChooser(LIBRARY));

    assertThat(shell.overlayHints().getValue())
        .extracting(ShortcutHint::label)
        .endsWith("New session", "Resume session", "Exit");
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
