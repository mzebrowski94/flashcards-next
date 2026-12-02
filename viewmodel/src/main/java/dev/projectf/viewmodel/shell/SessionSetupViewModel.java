package dev.projectf.viewmodel.shell;

import dev.projectf.core.library.Card;
import dev.projectf.core.library.Library;
import dev.projectf.core.library.LibraryScanner;
import dev.projectf.core.round.Mode;
import dev.projectf.core.round.Round;
import dev.projectf.viewmodel.UiThread;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableStringValue;
import javafx.beans.value.ObservableValue;
import org.jspecify.annotations.Nullable;

public final class SessionSetupViewModel {

  private static final String CHANGE_FOLDER_KEY = "Ctrl+O";
  private static final String RESCAN_KEY = "F5";
  private static final String SELECT_ALL_KEY = "Ctrl+A";
  private static final String DESELECT_ALL_KEY = "Ctrl+Shift+A";
  private static final String REVIEW_KEY = "1";
  private static final String QUIZ_KEY = "2";
  private static final String START_KEY = "Enter";
  private static final String TO_MODES_KEY = "Right";
  private static final String TO_TREE_KEY = "Left";
  private static final int QUIZ_COUNT_CHOICE = 3;
  private static final int HINTS_CHOICE = 4;
  private static final int HINT_WORDS_CHOICE = 5;
  private static final int START_CHOICE = 6;
  private static final int MAX_HINT_WORDS = 20;
  private static final List<Integer> QUIZ_PRESETS = List.of(10, 20, 50);
  private static final String DEFAULT_QUIZ_COUNT = "20";

  private final ShellViewModel shell;
  private final LibraryScanner scanner;
  private final LibraryChooser chooser;
  private final UiThread uiThread;
  private final Executor background;
  private final RandomGenerator random;
  private final RoundViewModel round;
  private final ReadOnlyObjectWrapper<@Nullable Path> library = new ReadOnlyObjectWrapper<>();
  private final ReadOnlyBooleanWrapper demo = new ReadOnlyBooleanWrapper();
  private final ReadOnlyObjectWrapper<List<TreeRowViewModel>> tree =
      new ReadOnlyObjectWrapper<>(List.of());
  private final ReadOnlyObjectWrapper<List<String>> unreadable =
      new ReadOnlyObjectWrapper<>(List.of());
  private final ReadOnlyBooleanWrapper loading = new ReadOnlyBooleanWrapper();
  private final ReadOnlyIntegerWrapper selectedDecks = new ReadOnlyIntegerWrapper();
  private final ReadOnlyIntegerWrapper selectedCards = new ReadOnlyIntegerWrapper();
  private final ReadOnlyObjectWrapper<Mode> mode = new ReadOnlyObjectWrapper<>(Mode.REVIEW);
  private final BooleanProperty shuffle = new SimpleBooleanProperty();
  private final StringProperty quizCount = new SimpleStringProperty(DEFAULT_QUIZ_COUNT);
  private final BooleanProperty hints = new SimpleBooleanProperty();
  private final StringProperty hintWords =
      new SimpleStringProperty(String.valueOf(Session.DEFAULT_HINT_WORDS));
  private final ObservableStringValue startReason;
  private final BooleanProperty modePanel = new SimpleBooleanProperty();
  private final Highlight modeChoices;
  private long scans;

  public SessionSetupViewModel(
      ShellViewModel shell,
      LibraryScanner scanner,
      LibraryChooser chooser,
      UiThread uiThread,
      Executor background,
      RandomGenerator random,
      RoundViewModel round) {
    this.shell = shell;
    this.scanner = scanner;
    this.chooser = chooser;
    this.uiThread = uiThread;
    this.background = background;
    this.random = random;
    this.round = round;
    startReason =
        Bindings.createStringBinding(
            () -> {
              if (loading.get()) {
                return shell.format("setup.loading");
              }
              if (selectedCards.get() == 0) {
                return shell.format("setup.noSelection");
              }
              if (mode.get() == Mode.QUIZ && quizCount.get().isEmpty()) {
                return shell.format("setup.noQuizCount");
              }
              return "";
            },
            shell.languageProperty(),
            loading,
            selectedCards,
            mode,
            quizCount);
    modeChoices =
        new Highlight(
            0,
            List.of(
                new Highlight.Choice(this::chooseReview),
                new Highlight.Choice(() -> shuffle.set(!shuffle.get())),
                new Highlight.Choice(this::chooseQuiz),
                new Highlight.Choice(() -> {}),
                new Highlight.Choice(() -> hints.set(!hints.get())),
                new Highlight.Choice(() -> {}, hints::get),
                new Highlight.Choice(this::start, () -> startReason.get().isEmpty())));
  }

  public List<Shortcut> shortcuts() {
    Shortcut arrows = modeChoices.arrows("Up", "Down");
    return List.of(
        new Shortcut(List.of(SELECT_ALL_KEY), "setup.selectAll", this::selectAll),
        new Shortcut(List.of(DESELECT_ALL_KEY), "setup.deselectAll", this::deselectAll),
        new Shortcut(List.of(REVIEW_KEY), "setup.review", this::chooseReview),
        new Shortcut(List.of(QUIZ_KEY), "setup.quiz", this::chooseQuiz),
        new Shortcut(List.of(START_KEY, "Ctrl+Enter"), "setup.start", this::start),
        new Shortcut(List.of(CHANGE_FOLDER_KEY), "setup.changeFolder", this::changeFolder),
        new Shortcut(List.of(RESCAN_KEY), "setup.rescan", this::rescan),
        new Shortcut(List.of("Esc"), "shell.back", () -> shell.open(Screen.HOME)),
        new Shortcut(arrows.keys(), "setup.move", arrows.action(), modePanel::get),
        new Shortcut(
            List.of("Space"), "setup.choose", pressed -> modeChoices.run(), modePanel::get),
        new Shortcut(
            List.of(TO_MODES_KEY, TO_TREE_KEY),
            "setup.panel",
            pressed -> modePanel.set(pressed.equals(TO_MODES_KEY))));
  }

  public void open(Path chosen) {
    demo.set(false);
    openLibrary(chosen, deck -> false);
  }

  public void openDemo(Path demoLibrary) {
    demo.set(true);
    mode.set(Mode.REVIEW);
    openLibrary(demoLibrary, deck -> true);
  }

  public void resume(Session session) {
    mode.set(session.mode());
    shuffle.set(session.shuffle());
    quizCount.set(String.valueOf(session.quizCount()));
    hints.set(session.hints());
    hintWords.set(String.valueOf(session.hintWords()));
    demo.set(false);
    openLibrary(session.library(), Set.copyOf(session.decks())::contains);
  }

  private void openLibrary(Path chosen, Predicate<Path> keep) {
    library.set(chosen);
    tree.set(List.of());
    modePanel.set(false);
    modeChoices.reset();
    selectionChanged();
    shell.open(Screen.SESSION_SETUP);
    scan(keep);
  }

  public void changeFolder() {
    Path current = library.get();
    if (current != null) {
      chooser
          .choose(
              shell.format("home.chooserTitle"),
              Objects.requireNonNullElse(current.getParent(), current))
          .ifPresent(this::open);
    }
  }

  public void rescan() {
    Set<Path> selected =
        tree.get().stream()
            .flatMap(TreeRowViewModel::selectedDecks)
            .map(TreeRowViewModel::deckPath)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    scan(selected::contains);
  }

  public void selectAll() {
    select(true);
  }

  public void deselectAll() {
    select(false);
  }

  public void chooseReview() {
    mode.set(Mode.REVIEW);
  }

  public void chooseQuiz() {
    mode.set(Mode.QUIZ);
  }

  public void chooseQuizCount(int count) {
    quizCount.set(clampedQuizCount(count));
  }

  public void chooseAllCards() {
    quizCount.set(clampedQuizCount(selectedCards.get()));
  }

  public String quizCountAfterTyping(String typed) {
    return numberAfterTyping(typed, quizCount.get(), this::clampedQuizCount);
  }

  public String hintWordsAfterTyping(String typed) {
    return numberAfterTyping(
        typed,
        hintWords.get(),
        count -> String.valueOf(Math.max(1, Math.min(count, MAX_HINT_WORDS))));
  }

  public void start() {
    Path root = library.get();
    if (!startReason.get().isEmpty() || root == null) {
      return;
    }
    List<TreeRowViewModel> decks =
        tree.get().stream().flatMap(TreeRowViewModel::selectedDecks).toList();
    List<Card> cards = decks.stream().flatMap(deck -> deck.cards().stream()).toList();
    Session session =
        new Session(
            root,
            decks.stream().map(TreeRowViewModel::deckPath).filter(Objects::nonNull).toList(),
            mode.get(),
            shuffle.get(),
            Integer.parseInt(quizCount.get().isEmpty() ? DEFAULT_QUIZ_COUNT : quizCount.get()),
            hints.get(),
            hintWords.get().isEmpty()
                ? Session.DEFAULT_HINT_WORDS
                : Integer.parseInt(hintWords.get()));
    if (!demo.get()) {
      shell.rememberSession(session);
    }
    if (mode.get() == Mode.REVIEW) {
      boolean shuffled = shuffle.get();
      round.start(
          () -> Round.review(cards, shuffled, random),
          session.hints(),
          session.hintWords(),
          demo.get());
    } else {
      int count = Integer.parseInt(quizCount.get());
      round.start(
          () -> Round.quiz(cards, count, random), session.hints(), session.hintWords(), demo.get());
    }
  }

  public ObservableStringValue libraryPath() {
    return Bindings.createStringBinding(
        () -> {
          if (demo.get()) {
            return shell.format("setup.demoLibrary");
          }
          return library.get() == null ? "" : String.valueOf(library.get());
        },
        shell.languageProperty(),
        library,
        demo);
  }

  public ObservableBooleanValue demo() {
    return demo.getReadOnlyProperty();
  }

  public ObservableValue<List<TreeRowViewModel>> tree() {
    return tree.getReadOnlyProperty();
  }

  public ObservableBooleanValue loading() {
    return loading.getReadOnlyProperty();
  }

  public ObservableBooleanValue empty() {
    return Bindings.createBooleanBinding(
        () -> !loading.get() && tree.get().isEmpty(), loading, tree);
  }

  public ObservableStringValue unreadableFiles() {
    return Bindings.createStringBinding(() -> String.join("\n", unreadable.get()), unreadable);
  }

  public ObservableBooleanValue hasUnreadableFiles() {
    return Bindings.createBooleanBinding(() -> !unreadable.get().isEmpty(), unreadable);
  }

  public ObservableStringValue summary() {
    return Bindings.createStringBinding(
        () ->
            shell.format(
                "setup.summary",
                shell.count("count.deck", selectedDecks.get()),
                shell.count("count.card", selectedCards.get())),
        shell.languageProperty(),
        selectedDecks,
        selectedCards);
  }

  public ObservableBooleanValue reviewChosen() {
    return mode.isEqualTo(Mode.REVIEW);
  }

  public ObservableBooleanValue quizChosen() {
    return mode.isEqualTo(Mode.QUIZ);
  }

  public BooleanProperty modePanel() {
    return modePanel;
  }

  public ObservableBooleanValue reviewHighlighted() {
    return highlighted(0);
  }

  public ObservableBooleanValue shuffleHighlighted() {
    return highlighted(1);
  }

  public ObservableBooleanValue quizHighlighted() {
    return highlighted(2);
  }

  public ObservableBooleanValue quizCountHighlighted() {
    return highlighted(QUIZ_COUNT_CHOICE);
  }

  public ObservableBooleanValue hintsHighlighted() {
    return highlighted(HINTS_CHOICE);
  }

  public ObservableBooleanValue hintWordsHighlighted() {
    return highlighted(HINT_WORDS_CHOICE);
  }

  public ObservableBooleanValue startHighlighted() {
    return highlighted(START_CHOICE);
  }

  public BooleanProperty shuffle() {
    return shuffle;
  }

  public StringProperty quizCount() {
    return quizCount;
  }

  public BooleanProperty hints() {
    return hints;
  }

  public StringProperty hintWords() {
    return hintWords;
  }

  public ObservableBooleanValue hintWordsDisabled() {
    return hints.not();
  }

  public List<Integer> quizPresets() {
    return QUIZ_PRESETS;
  }

  public ObservableBooleanValue quizCountChosen(int preset) {
    return quizCount.isEqualTo(String.valueOf(preset));
  }

  public ObservableBooleanValue allCardsChosen() {
    return Bindings.createBooleanBinding(
        () -> quizCount.get().equals(String.valueOf(selectedCards.get())),
        quizCount,
        selectedCards);
  }

  public ObservableBooleanValue startDisabled() {
    return Bindings.createBooleanBinding(() -> !startReason.get().isEmpty(), startReason);
  }

  public ObservableStringValue startReason() {
    return startReason;
  }

  public ObservableStringValue libraryCaption() {
    return shell.text("setup.library");
  }

  public ObservableStringValue changeFolderText() {
    return shell.text("setup.changeFolder");
  }

  public ObservableStringValue rescanText() {
    return shell.text("setup.rescan");
  }

  public ObservableStringValue treeTitle() {
    return shell.text("setup.tree");
  }

  public ObservableStringValue selectAllText() {
    return shell.text("setup.selectAll");
  }

  public ObservableStringValue deselectAllText() {
    return shell.text("setup.deselectAll");
  }

  public ObservableStringValue emptyText() {
    return shell.text("setup.empty");
  }

  public ObservableStringValue unreadableTitle() {
    return shell.text("setup.unreadable");
  }

  public ObservableStringValue modeTitle() {
    return shell.text("setup.mode");
  }

  public ObservableStringValue reviewText() {
    return shell.text("setup.review");
  }

  public ObservableStringValue reviewDescription() {
    return shell.text("setup.review.description");
  }

  public ObservableStringValue shuffleText() {
    return shell.text("setup.shuffle");
  }

  public ObservableStringValue quizText() {
    return shell.text("setup.quiz");
  }

  public ObservableStringValue quizDescription() {
    return shell.text("setup.quiz.description");
  }

  public ObservableStringValue allCardsText() {
    return shell.text("setup.allCards");
  }

  public ObservableStringValue orText() {
    return shell.text("setup.or");
  }

  public ObservableStringValue optionsTitle() {
    return shell.text("setup.options");
  }

  public ObservableStringValue hintsText() {
    return shell.text("setup.hints");
  }

  public ObservableStringValue hintWordsText() {
    return shell.text("setup.hintWords");
  }

  public ObservableStringValue startText() {
    return shell.text("setup.start");
  }

  public String changeFolderKey() {
    return CHANGE_FOLDER_KEY;
  }

  public String rescanKey() {
    return RESCAN_KEY;
  }

  public String selectAllKey() {
    return SELECT_ALL_KEY;
  }

  public String deselectAllKey() {
    return DESELECT_ALL_KEY;
  }

  public String reviewKey() {
    return REVIEW_KEY;
  }

  public String quizKey() {
    return QUIZ_KEY;
  }

  public String startKey() {
    return START_KEY;
  }

  private void scan(Predicate<Path> keep) {
    Path root = library.get();
    if (root == null) {
      return;
    }
    long request = ++scans;
    loading.set(true);
    background.execute(() -> {
      Library scanned = scanner.scan(root);
      uiThread.execute(() -> {
        if (request == scans) {
          show(scanned, keep);
        }
      });
    });
  }

  private void show(Library scanned, Predicate<Path> keep) {
    Path root = scanned.root();
    List<TreeRowViewModel> rows =
        Stream.concat(
                scanned.categories().stream()
                    .map(category ->
                        TreeRowViewModel.forCategory(
                            category, root, shell, this::selectionChanged)),
                scanned.decks().stream()
                    .map(deck ->
                        TreeRowViewModel.forDeck(deck, root, shell, this::selectionChanged)))
            .toList();
    rows.forEach(row -> row.restore(keep));
    tree.set(rows);
    unreadable.set(
        scanned.unreadable().stream()
            .map(file -> String.valueOf(root.relativize(file.path())))
            .toList());
    loading.set(false);
    selectionChanged();
  }

  private void select(boolean selected) {
    tree.get().forEach(row -> row.select(selected));
    selectionChanged();
  }

  private void selectionChanged() {
    tree.get().forEach(TreeRowViewModel::refresh);
    List<TreeRowViewModel> decks =
        tree.get().stream().flatMap(TreeRowViewModel::selectedDecks).toList();
    selectedDecks.set(decks.size());
    selectedCards.set(decks.stream().mapToInt(deck -> deck.cards().size()).sum());
  }

  private ObservableBooleanValue highlighted(int choice) {
    return modePanel.and(modeChoices.on(choice));
  }

  private static String numberAfterTyping(String typed, String shown, IntFunction<String> clamped) {
    if (typed.isEmpty()) {
      return typed;
    }
    if (!typed.chars().allMatch(Character::isDigit) || typed.length() > 9) {
      return shown;
    }
    return clamped.apply(Integer.parseInt(typed));
  }

  private String clampedQuizCount(int count) {
    int upper = selectedCards.get() == 0 ? count : selectedCards.get();
    return String.valueOf(Math.max(1, Math.min(count, upper)));
  }
}
