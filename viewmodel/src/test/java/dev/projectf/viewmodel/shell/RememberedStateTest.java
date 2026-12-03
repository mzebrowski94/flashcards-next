package dev.projectf.viewmodel.shell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.projectf.core.library.Card;
import dev.projectf.core.library.Deck;
import dev.projectf.core.library.DemoLibrary;
import dev.projectf.core.library.Library;
import dev.projectf.core.model.Model;
import dev.projectf.core.round.Mode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class RememberedStateTest {

  @TempDir Path folders;

  private final FakeStore store = new FakeStore();
  private final List<Path> chooserStarts = new ArrayList<>();

  @Test
  void withNothingStoredTheSystemDecidesAndNothingIsSaved() {
    ShellViewModel shell = shell();

    assertThat(List.of(shell.languageProperty().get(), shell.colourModeProperty().get()))
        .extracting(Enum::name)
        .containsExactly("ENGLISH", "DARK");
    assertThat(store.saved).extracting(StoredState::language).isEmpty();
  }

  @Test
  void theStoredLanguageAndColourModeWinOverTheSystemAndAChangeIsSaved() {
    store.state = StoredState.NONE.withLanguage(Language.POLISH).withColourMode(ColourMode.LIGHT);
    ShellViewModel shell = shell();

    assertThat(shell.appName().get()).isEqualTo("Fiszki");
    assertThat(shell.colourModeProperty().get()).isEqualTo(ColourMode.LIGHT);

    shell.press("Ctrl+L", false);
    shell.press("Ctrl+D", false);

    assertThat(store.saved)
        .extracting(StoredState::language, StoredState::colourMode)
        .containsExactly(
            tuple(Language.ENGLISH, ColourMode.LIGHT), tuple(Language.ENGLISH, ColourMode.DARK));
  }

  @Test
  void theZoomSurvivesARestart() {
    ShellViewModel shell = shell();
    shell.zoomIn();
    shell.zoomIn();
    store.state = store.saved.getLast();

    ShellViewModel restarted = shell();

    assertThat(List.of(shell.zoomText().get(), restarted.zoomText().get()))
        .extracting(String::valueOf)
        .containsExactly("120%", "120%");
  }

  @Test
  void theTranslationTargetSurvivesARestart() {
    ShellViewModel shell = shell();
    AiPanelViewModel ai = ai(shell);
    boolean before = ai.translationIntoPolish().get();
    ai.switchTranslationTarget();
    store.state = store.saved.getLast();

    AiPanelViewModel restarted = ai(shell());

    assertThat(List.of(before, restarted.translationIntoPolish().get()))
        .containsExactly(false, true);
    assertThat(store.saved)
        .extracting(StoredState::translationTarget)
        .containsExactly(Language.POLISH);
  }

  @Test
  void startingARoundStoresTheSession() throws IOException {
    Path library = Files.createDirectory(folders.resolve("notes"));
    ShellViewModel shell = shell();
    SessionSetupViewModel setup = setup(shell, library("Java.md", "Mixed.md"));
    setup.open(library);
    setup.tree().getValue().getFirst().toggle();
    setup.chooseQuiz();
    setup.chooseQuizCount(1);
    setup.hints().set(true);
    setup.hintWords().set("6");

    shell.press("Enter", false);

    assertThat(store.saved)
        .extracting(StoredState::session)
        .containsExactly(
            new Session(library, List.of(Path.of("Java.md")), Mode.QUIZ, false, 1, true, 6));
  }

  @Test
  void resumeRestoresTheSessionWithARemovedDeckDroppedAndANewDeckUnselected() throws IOException {
    Path library = Files.createDirectory(folders.resolve("notes"));
    store.state =
        StoredState.NONE.withSession(
            new Session(
                library,
                List.of(Path.of("Java.md"), Path.of("Gone.md")),
                Mode.QUIZ,
                true,
                7,
                true,
                9));
    ShellViewModel shell = shell();
    SessionSetupViewModel setup = setup(shell, library("Java.md", "New.md"));
    HomeViewModel home = home(shell, setup);

    assertThat(home.resumeDisabled().get()).isFalse();
    assertThat(home.lastSessionText().get()).isEqualTo("notes · Quiz\n" + library);

    shell.press("2", false);

    assertThat(shell.screenProperty().get()).isEqualTo(Screen.SESSION_SETUP);
    assertThat(setup.tree().getValue())
        .extracting(TreeRowViewModel::name, row -> row.checked().get())
        .containsExactly(tuple("Java", true), tuple("New", false));
    assertThat(setup.quizChosen().get()).isTrue();
    assertThat(setup.shuffle().get()).isTrue();
    assertThat(setup.quizCount().get()).isEqualTo("7");
    assertThat(setup.hints().get()).isTrue();
    assertThat(setup.hintWords().get()).isEqualTo("9");
  }

  @Test
  void theHomeHighlightStopsOnAnEnabledResumeAndEnterResumes() throws IOException {
    Path library = Files.createDirectory(folders.resolve("notes"));
    store.state =
        StoredState.NONE.withSession(
            new Session(library, List.of(Path.of("Java.md")), Mode.REVIEW, false, 20, false, 4));
    ShellViewModel shell = shell();
    SessionSetupViewModel setup = setup(shell, library("Java.md"));
    HomeViewModel home = home(shell, setup);

    shell.press("Down", false);
    String highlighted = HomeViewModelTest.highlighted(home);
    shell.press("Enter", false);

    assertThat(highlighted).isEqualTo("Resume session");
    assertThat(shell.screenProperty().get()).isEqualTo(Screen.SESSION_SETUP);
    assertThat(setup.libraryPath().get()).isEqualTo(library.toString());
  }

  @Test
  void resumeIsDisabledWithTheFolderWhenTheLibraryIsGone() {
    Path gone = folders.resolve("gone");
    store.state =
        StoredState.NONE.withSession(
            new Session(gone, List.of(), Mode.REVIEW, false, 20, false, 4));
    ShellViewModel shell = shell();
    SessionSetupViewModel setup = setup(shell, library());
    HomeViewModel home = home(shell, setup);

    assertThat(home.resumeDisabled().get()).isTrue();
    assertThat(home.resumeReason().get())
        .isEqualTo("The folder of the last session is gone: " + gone);
    assertThat(home.lastSessionText().get()).isEqualTo(home.resumeReason().get());

    shell.press("2", false);

    assertThat(shell.screenProperty().get()).isEqualTo(Screen.HOME);
  }

  @Test
  void theChooserStartsInTheParentOfTheLastLibrary() {
    Path library = folders.resolve("notes");
    store.state =
        StoredState.NONE.withSession(
            new Session(library, List.of(), Mode.REVIEW, false, 20, false, 4));
    ShellViewModel shell = shell();
    HomeViewModel home = home(shell, setup(shell, library()));

    home.newSession();

    assertThat(chooserStarts).containsExactly(folders);
  }

  private ShellViewModel shell() {
    return new ShellViewModel(Locale.ENGLISH, () -> ColourMode.DARK, () -> {}, store);
  }

  private SessionSetupViewModel setup(ShellViewModel shell, Library library) {
    SessionSetupViewModel setup =
        new SessionSetupViewModel(
            shell,
            root -> new Library(root, library.categories(), library.decks(), List.of()),
            this::choose,
            Runnable::run,
            Runnable::run,
            new Random(3),
            new RoundViewModel(
                shell,
                () -> Instant.EPOCH,
                new RoundSummaryViewModel(shell, () -> Instant.EPOCH),
                ai(shell)));
    shell.declareShortcuts(Screen.SESSION_SETUP, setup.shortcuts());
    return setup;
  }

  private static AiPanelViewModel ai(ShellViewModel shell) {
    return new AiPanelViewModel(
        shell, Model.none(), Model.none(), Runnable::run, Runnable::run, () -> Instant.EPOCH);
  }

  private HomeViewModel home(ShellViewModel shell, SessionSetupViewModel setup) {
    HomeViewModel home =
        new HomeViewModel(shell, setup, this::choose, Path.of("home"), DemoLibrary.bundled());
    shell.declareShortcuts(Screen.HOME, home.shortcuts());
    return home;
  }

  private Optional<Path> choose(String title, Path startFolder) {
    chooserStarts.add(startFolder);
    return Optional.empty();
  }

  private Library library(String... deckFiles) {
    Path root = folders.resolve("notes");
    return new Library(
        root,
        List.of(),
        Stream.of(deckFiles)
            .map(file -> {
              String name = file.replace(".md", "");
              return new Deck(
                  name, root.resolve(file), List.of(new Card(name + "?", "", name, List.of())));
            })
            .toList(),
        List.of());
  }

  private static final class FakeStore implements StateStore {

    private StoredState state = StoredState.NONE;
    private final List<StoredState> saved = new ArrayList<>();

    @Override
    public StoredState load() {
      return state;
    }

    @Override
    public void save(StoredState changed) {
      saved.add(changed);
    }
  }
}
