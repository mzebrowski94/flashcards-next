package dev.projectf.viewmodel.shell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.projectf.core.library.Card;
import dev.projectf.core.library.Category;
import dev.projectf.core.library.Deck;
import dev.projectf.core.library.Library;
import dev.projectf.core.library.LibraryScanner;
import dev.projectf.core.library.UnreadableFile;
import dev.projectf.core.model.Model;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

final class SessionSetupViewModelTest {

  private static final Path ROOT = Path.of("notes");
  private static final Path OTHER = Path.of("other");
  private static final Deck MEMORY = deck(ROOT.resolve("Java/JVM/Memory.md"), "p1");
  private static final Deck COLLECTIONS = deck(ROOT.resolve("Java/Collections.md"), "k1", "k2");
  private static final Deck THREADS = deck(ROOT.resolve("Java/Threads.md"), "w1");
  private static final Deck MIXED = deck(ROOT.resolve("Mixed.md"), "m1");
  private static final Library LIBRARY = library(List.of(COLLECTIONS, THREADS), List.of(MIXED));
  private static final List<String> TREE_ORDER = List.of("p1", "k1", "k2", "w1", "m1");

  private final ShellViewModel shell =
      new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, () -> {});
  private final RoundViewModel round =
      new RoundViewModel(
          shell,
          () -> Instant.EPOCH,
          new RoundSummaryViewModel(shell, () -> Instant.EPOCH),
          new AiPanelViewModel(
              shell,
              Model.none(),
              Model.none(),
              Runnable::run,
              Runnable::run,
              () -> Instant.EPOCH));
  private final FakeScanner scanner = new FakeScanner();
  private final List<Runnable> pendingScans = new ArrayList<>();
  private @Nullable Path chosenFolder;
  private boolean scanInBackgroundLater;
  private final SessionSetupViewModel setup =
      new SessionSetupViewModel(
          shell,
          scanner,
          (title, startFolder) -> Optional.ofNullable(chosenFolder),
          Runnable::run,
          task -> {
            if (scanInBackgroundLater) {
              pendingScans.add(task);
            } else {
              task.run();
            }
          },
          new Random(7),
          round);

  {
    shell.declareShortcuts(Screen.SESSION_SETUP, setup.shortcuts());
  }

  @Test
  void checkingACategoryChecksEverythingBelowIt() {
    setup.open(ROOT);

    row("Java").toggle();

    assertThat(rows(setup.tree().getValue()))
        .extracting(row -> row.name(), row -> row.checked().get(), row -> row.indeterminate().get())
        .containsExactly(
            tuple("Java", true, false),
            tuple("JVM", true, false),
            tuple("Memory", true, false),
            tuple("Collections", true, false),
            tuple("Threads", true, false),
            tuple("Mixed", false, false));
    assertThat(setup.summary().get()).isEqualTo("3 decks selected · 4 cards");
  }

  @Test
  void aPartlyCheckedCategoryIsIndeterminate() {
    setup.open(ROOT);
    row("Java").toggle();

    row("Memory").toggle();

    assertThat(rows(setup.tree().getValue()))
        .extracting(row -> row.name(), row -> row.checked().get(), row -> row.indeterminate().get())
        .startsWith(
            tuple("Java", false, true), tuple("JVM", false, false), tuple("Memory", false, false));
    assertThat(setup.summary().get()).isEqualTo("2 decks selected · 3 cards");

    row("Java").toggle();

    assertThat(setup.summary().get()).isEqualTo("3 decks selected · 4 cards");
  }

  @Test
  void selectAllAndDeselectAllChangeTheSummaryInPolishPlurals() {
    setup.open(ROOT);
    shell.toggleLanguage();

    assertThat(setup.summary().get()).isEqualTo("Wybrano 0 zestawów · 0 kart");

    shell.press("Ctrl+A", false);

    assertThat(setup.summary().get()).isEqualTo("Wybrano 4 zestawy · 5 kart");
    assertThat(rows(setup.tree().getValue()))
        .extracting(row -> row.countText().get())
        .containsExactly("4 karty", "1 karta", "1 karta", "2 karty", "1 karta", "1 karta");

    shell.press("Ctrl+Shift+A", false);

    assertThat(setup.summary().get()).isEqualTo("Wybrano 0 zestawów · 0 kart");
  }

  @Test
  void startIsDisabledWithItsReasonUntilACardIsSelected() {
    setup.open(ROOT);

    assertThat(setup.startDisabled().get()).isTrue();
    assertThat(setup.startReason().get()).isEqualTo("Select at least one deck");

    shell.press("Enter", false);

    assertThat(shell.screenTitle().get()).isEqualTo("New session");

    row("Threads").toggle();

    assertThat(setup.startDisabled().get()).isFalse();
    assertThat(setup.startReason().get()).isEmpty();
  }

  @Test
  void theQuizCountIsClampedToOneAndTheSelectedCards() {
    setup.open(ROOT);
    shell.press("Ctrl+A", false);
    shell.press("2", false);

    assertThat(setup.quizCountAfterTyping("500")).isEqualTo("5");
    assertThat(setup.quizCountAfterTyping("0")).isEqualTo("1");
    assertThat(setup.quizCountAfterTyping("3")).isEqualTo("3");
    assertThat(setup.quizCountAfterTyping("3a")).isEqualTo("20");

    setup.chooseQuizCount(10);

    assertThat(setup.quizCount().get()).isEqualTo("5");
    assertThat(setup.allCardsChosen().get()).isTrue();

    setup.quizCount().set("");

    assertThat(setup.startReason().get()).isEqualTo("Enter the number of quiz cards");
  }

  @Test
  void reviewShowsEverySelectedCardInTreeOrder() {
    setup.open(ROOT);
    shell.press("Ctrl+A", false);

    shell.press("Enter", false);

    assertThat(shell.screenTitle().get()).isEqualTo("Review");
    assertThat(roundQuestions())
        .extracting(Function.identity())
        .containsExactlyElementsOf(TREE_ORDER);
  }

  @Test
  void shuffledReviewShowsEverySelectedCardInAnotherOrder() {
    setup.open(ROOT);
    shell.press("Ctrl+A", false);
    setup.shuffle().set(true);

    shell.press("Ctrl+Enter", false);

    assertThat(roundQuestions())
        .extracting(Function.identity())
        .containsExactlyInAnyOrderElementsOf(TREE_ORDER)
        .isNotEqualTo(TREE_ORDER);
  }

  @Test
  void quizDrawsTheChosenNumberOfDistinctCards() {
    setup.open(ROOT);
    shell.press("Ctrl+A", false);
    shell.press("2", false);
    setup.quizCount().set("3");

    shell.press("Enter", false);

    assertThat(setup.quizChosen().get()).isTrue();
    assertThat(roundQuestions())
        .extracting(Function.identity())
        .hasSize(3)
        .doesNotHaveDuplicates()
        .isSubsetOf(TREE_ORDER);
  }

  @Test
  void againOnTheSummaryGoesThroughTheSameCardsReshuffled() {
    setup.open(ROOT);
    shell.press("Ctrl+A", false);
    setup.shuffle().set(true);
    shell.press("Enter", false);
    List<String> first = roundQuestions();

    shell.press("1", false);

    assertThat(roundQuestions())
        .extracting(Function.identity())
        .containsExactlyInAnyOrderElementsOf(first)
        .isNotEqualTo(first);
  }

  @Test
  void againOnTheSummaryKeepsTheOrderWithoutShuffle() {
    setup.open(ROOT);
    shell.press("Ctrl+A", false);
    shell.press("Enter", false);
    roundQuestions();

    shell.press("R", false);

    assertThat(roundQuestions())
        .extracting(Function.identity())
        .containsExactlyElementsOf(TREE_ORDER);
  }

  @Test
  void newQuizOnTheSummaryDrawsANewSetOfTheSameSize() {
    setup.open(ROOT);
    shell.press("Ctrl+A", false);
    shell.press("2", false);
    setup.quizCount().set("2");
    shell.press("Enter", false);
    List<String> first = roundQuestions();

    shell.press("1", false);

    assertThat(roundQuestions())
        .extracting(Function.identity())
        .hasSize(2)
        .doesNotHaveDuplicates()
        .isSubsetOf(TREE_ORDER)
        .isNotEqualTo(first);
  }

  @Test
  void changeMaterialsAndTheBackButtonOnTheSummaryKeepTheSelection() {
    List<Runnable> ways = List.of(() -> shell.press("2", false), shell::back);
    for (Runnable way : ways) {
      setup.open(ROOT);
      row("Collections").toggle();
      shell.press("Enter", false);
      roundQuestions();

      way.run();

      assertThat(shell.screenTitle().get()).isEqualTo("New session");
      assertThat(setup.summary().get()).isEqualTo("1 deck selected · 2 cards");
    }
  }

  @Test
  void aRescanKeepsTheDecksStillThereAndDropsTheRest() {
    setup.open(ROOT);
    row("Collections").toggle();
    row("Mixed").toggle();
    Deck added = deck(ROOT.resolve("Added.md"), "a1");
    scanner.library = library(List.of(COLLECTIONS, THREADS), List.of(added));

    shell.press("F5", false);

    assertThat(rows(setup.tree().getValue()))
        .extracting(row -> row.name(), row -> row.checked().get())
        .containsExactly(
            tuple("Java", false),
            tuple("JVM", false),
            tuple("Memory", false),
            tuple("Collections", true),
            tuple("Threads", false),
            tuple("Added", false));
    assertThat(setup.summary().get()).isEqualTo("1 deck selected · 2 cards");
  }

  @Test
  void anotherFolderStartsWithNothingSelected() {
    setup.open(ROOT);
    shell.press("Ctrl+A", false);
    chosenFolder = OTHER;

    shell.press("Ctrl+O", false);

    assertThat(setup.libraryPath().get()).isEqualTo(OTHER.toString());
    assertThat(setup.summary().get()).isEqualTo("0 decks selected · 0 cards");
  }

  @Test
  void theTreeWaitsForTheScanBehindALoadingState() {
    scanInBackgroundLater = true;
    setup.open(ROOT);

    assertThat(setup.loading().get()).isTrue();
    assertThat(setup.empty().get()).isFalse();
    assertThat(setup.startReason().get()).isEqualTo("Reading the folder");

    pendingScans.forEach(Runnable::run);

    assertThat(setup.loading().get()).isFalse();
    assertThat(setup.tree().getValue()).extracting(TreeRowViewModel::name).hasSize(2);
  }

  @Test
  void aLibraryWithoutCardsShowsTheEmptyState() {
    scanner.library = new Library(ROOT, List.of(), List.of(), List.of());

    setup.open(ROOT);

    assertThat(setup.empty().get()).isTrue();
    assertThat(setup.emptyText().get()).isEqualTo("This folder holds no cards.");
  }

  @Test
  void unreadableFilesShowAsANotice() {
    scanner.library =
        new Library(
            ROOT,
            List.of(),
            List.of(MIXED),
            List.of(new UnreadableFile(ROOT.resolve("Broken.md"), "not UTF-8 text")));

    setup.open(ROOT);

    assertThat(setup.hasUnreadableFiles().get()).isTrue();
    assertThat(setup.unreadableFiles().get()).isEqualTo("Broken.md");
    assertThat(setup.empty().get()).isFalse();
  }

  @Test
  void rightMovesTheHighlightIntoTheModePanelAndLeftTakesItBack() {
    setup.open(ROOT);
    shell.press("Ctrl+A", false);

    assertThat(highlighted()).isEmpty();

    shell.press("Right", false);

    assertThat(highlighted()).isEqualTo("review");

    List<String> steps = new ArrayList<>();
    for (int step = 0; step < 6; step++) {
      shell.press("Down", false);
      steps.add(highlighted());
    }

    assertThat(steps)
        .extracting(Function.identity())
        .containsExactly("shuffle", "quiz", "quiz count", "hints", "start", "start");

    shell.press("Up", false);

    assertThat(highlighted()).isEqualTo("hints");

    shell.press("Left", false);

    assertThat(highlighted()).isEmpty();

    shell.press("Right", false);

    assertThat(highlighted()).isEqualTo("hints");
  }

  @Test
  void theHighlightSkipsStartWhileNothingCanStart() {
    setup.open(ROOT);
    shell.press("Right", false);

    for (int step = 0; step < 6; step++) {
      shell.press("Down", false);
    }

    assertThat(highlighted()).isEqualTo("hints");
  }

  @Test
  void spaceChoosesTheHighlightedModeAndFlipsShuffle() {
    setup.open(ROOT);
    shell.press("Right", false);
    shell.press("Down", false);

    shell.press("Space", false);

    assertThat(setup.shuffle().get()).isTrue();

    shell.press("Space", false);

    assertThat(setup.shuffle().get()).isFalse();

    shell.press("Down", false);
    shell.press("Space", false);

    assertThat(setup.quizChosen().get()).isTrue();

    shell.press("Up", false);
    shell.press("Up", false);
    shell.press("Space", false);

    assertThat(setup.reviewChosen().get()).isTrue();
  }

  @Test
  void spaceOnStartStartsTheRound() {
    setup.open(ROOT);
    shell.press("Ctrl+A", false);
    shell.press("Right", false);
    for (int step = 0; step < 5; step++) {
      shell.press("Down", false);
    }

    shell.press("Space", false);

    assertThat(shell.screenTitle().get()).isEqualTo("Review");
  }

  @Test
  void aNewSessionHasHintsOffWithFourWordsAndTheWordsFieldDisabled() {
    setup.open(ROOT);

    assertThat(List.of(setup.hints().get(), setup.hintWordsDisabled().get()))
        .extracting(Function.identity())
        .containsExactly(false, true);
    assertThat(setup.hintWords().get()).isEqualTo("4");
  }

  @Test
  void spaceFlipsHintsAndTheHighlightReachesTheWordsFieldOnlyWhileHintsIsOn() {
    setup.open(ROOT);
    shell.press("Ctrl+A", false);
    shell.press("Right", false);
    for (int step = 0; step < 4; step++) {
      shell.press("Down", false);
    }
    List<String> steps = new ArrayList<>();

    shell.press("Space", false);
    steps.add(hintsState());
    shell.press("Down", false);
    steps.add(highlighted());
    shell.press("Down", false);
    steps.add(highlighted());
    shell.press("Up", false);
    shell.press("Up", false);
    shell.press("Space", false);
    steps.add(hintsState());
    shell.press("Down", false);
    steps.add(highlighted());

    assertThat(steps)
        .extracting(Function.identity())
        .containsExactly(
            "hints on, words enabled", "hint words", "start", "hints off, words disabled", "start");
  }

  @Test
  void aRoundStartedWithHintsShowsTheHintOfItsWordCountBeforeTheAnswer() {
    setup.open(ROOT);
    shell.press("Ctrl+A", false);
    setup.hints().set(true);
    setup.hintWords().set("7");

    setup.start();
    String hint = round.nextText().get();
    shell.press("Space", false);

    assertThat(List.of(hint, round.nextText().get(), String.valueOf(round.hintWords().get())))
        .extracting(Function.identity())
        .containsExactly("Show hint", "Show answer", "7");
  }

  @Test
  void theWordsFieldTakesOnlyDigitsFromOneToTwenty() {
    setup.open(ROOT);

    assertThat(List.of("7", "0", "25", "123", "x", "1a", ""))
        .extracting(setup::hintWordsAfterTyping)
        .containsExactly("7", "1", "20", "20", "4", "4", "");
  }

  @Test
  void inTheTreeTheArrowsAndSpaceStayWithTheTree() {
    setup.open(ROOT);

    assertThat(shell.press("Down", false)).isFalse();
    assertThat(shell.press("Space", false)).isFalse();

    shell.press("Right", false);

    assertThat(shell.press("Down", false)).isTrue();

    shell.press("Left", false);

    assertThat(shell.press("Up", false)).isFalse();
    assertThat(highlighted()).isEmpty();
  }

  @Test
  void escReturnsToHome() {
    setup.open(ROOT);

    shell.press("Esc", false);

    assertThat(shell.screenTitle().get()).isEqualTo("Home");
  }

  private String hintsState() {
    return (setup.hints().get() ? "hints on" : "hints off")
        + (setup.hintWordsDisabled().get() ? ", words disabled" : ", words enabled");
  }

  private String highlighted() {
    return Stream.of(
            Map.entry("review", setup.reviewHighlighted()),
            Map.entry("shuffle", setup.shuffleHighlighted()),
            Map.entry("quiz", setup.quizHighlighted()),
            Map.entry("quiz count", setup.quizCountHighlighted()),
            Map.entry("hints", setup.hintsHighlighted()),
            Map.entry("hint words", setup.hintWordsHighlighted()),
            Map.entry("start", setup.startHighlighted()))
        .filter(choice -> choice.getValue().get())
        .map(Map.Entry::getKey)
        .collect(Collectors.joining(", "));
  }

  private TreeRowViewModel row(String name) {
    return rows(setup.tree().getValue())
        .filter(row -> row.name().equals(name))
        .findFirst()
        .orElseThrow();
  }

  private static Stream<TreeRowViewModel> rows(List<TreeRowViewModel> level) {
    return level.stream().flatMap(row -> Stream.concat(Stream.of(row), rows(row.children())));
  }

  private static Library library(List<Deck> javaDecks, List<Deck> rootDecks) {
    Category jvm = new Category("JVM", List.of(), List.of(MEMORY));
    return new Library(
        ROOT, List.of(new Category("Java", List.of(jvm), javaDecks)), rootDecks, List.of());
  }

  private List<String> roundQuestions() {
    List<String> questions = new ArrayList<>();
    while (shell.screenProperty().get() == Screen.ROUND) {
      questions.add(round.question().get());
      shell.press("Space", false);
      shell.press("Space", false);
    }
    return questions;
  }

  private static Deck deck(Path file, String... questions) {
    String name = file.getFileName().toString().replace(".md", "");
    return new Deck(
        name,
        file,
        Stream.of(questions).map(question -> new Card(question, "", name, List.of())).toList());
  }

  private static final class FakeScanner implements LibraryScanner {

    private Library library = LIBRARY;

    @Override
    public Library scan(Path root) {
      return root.equals(ROOT) ? library : new Library(root, List.of(), List.of(), List.of());
    }
  }
}
