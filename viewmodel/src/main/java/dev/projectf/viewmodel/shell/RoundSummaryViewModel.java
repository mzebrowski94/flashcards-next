package dev.projectf.viewmodel.shell;

import dev.projectf.core.library.Card;
import dev.projectf.core.round.Mode;
import dev.projectf.core.round.Round;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableStringValue;
import javafx.beans.value.ObservableValue;

public final class RoundSummaryViewModel {

  private static final String AGAIN_KEY = "1";
  private static final String CHANGE_MATERIALS_KEY = "2";
  private static final String MAIN_MENU_KEY = "3";
  private static final String GUARDED_KEY = "Enter";
  private static final int AGAIN = 0;
  private static final int CHANGE_MATERIALS = 1;
  private static final int MAIN_MENU = 2;
  private static final Duration ENTER_GUARD = Duration.ofMillis(500);

  private final ShellViewModel shell;
  private final InstantSource clock;
  private final Highlight highlight;
  private final ReadOnlyObjectWrapper<Round> round =
      new ReadOnlyObjectWrapper<>(new Round(Mode.REVIEW, List.of()));
  private final ReadOnlyObjectWrapper<Duration> taken = new ReadOnlyObjectWrapper<>(Duration.ZERO);
  private Runnable nextRound = () -> {};
  private Instant openedAt = Instant.EPOCH;

  public RoundSummaryViewModel(ShellViewModel shell, InstantSource clock) {
    this.shell = shell;
    this.clock = clock;
    highlight =
        new Highlight(
            AGAIN,
            List.of(
                new Highlight.Choice(this::again),
                new Highlight.Choice(this::changeMaterials),
                new Highlight.Choice(this::mainMenu)));
    shell.declareBack(Screen.ROUND_SUMMARY, this::changeMaterials);
  }

  void show(Round finished, Duration roundTime, Runnable nextRound) {
    round.set(finished);
    taken.set(roundTime);
    this.nextRound = nextRound;
    openedAt = clock.instant();
    highlight.reset();
    shell.declareShortcuts(
        Screen.ROUND_SUMMARY,
        List.of(
            new Shortcut(List.of(AGAIN_KEY, "R"), againLabel(), this::again),
            new Shortcut(
                List.of(CHANGE_MATERIALS_KEY), "summary.changeMaterials", this::changeMaterials),
            new Shortcut(List.of(MAIN_MENU_KEY, "Esc"), "summary.mainMenu", this::mainMenu),
            highlight.arrows("Left", "Right"),
            new Shortcut(List.of(GUARDED_KEY), "highlight.run", this::runUnlessJustOpened)));
    shell.open(Screen.ROUND_SUMMARY);
  }

  public void again() {
    nextRound.run();
  }

  private void runUnlessJustOpened() {
    if (Duration.between(openedAt, clock.instant()).compareTo(ENTER_GUARD) >= 0) {
      highlight.run();
    }
  }

  public void changeMaterials() {
    shell.open(Screen.SESSION_SETUP);
  }

  public void mainMenu() {
    shell.open(Screen.HOME);
  }

  public ObservableStringValue mode() {
    return Bindings.createStringBinding(
        () ->
            shell.format(
                round.get().mode() == Mode.REVIEW ? "screen.review.title" : "screen.quiz.title"),
        shell.languageProperty(),
        round);
  }

  public ObservableStringValue cards() {
    return Bindings.createStringBinding(() -> String.valueOf(round.get().cards().size()), round);
  }

  public ObservableStringValue time() {
    return Bindings.createStringBinding(
        () ->
            String.format(
                Locale.ROOT, "%02d:%02d", taken.get().toMinutes(), taken.get().toSecondsPart()),
        taken);
  }

  public ObservableValue<List<CoveredDeck>> decks() {
    return Bindings.createObjectBinding(this::coveredDecks, shell.languageProperty(), round);
  }

  private List<CoveredDeck> coveredDecks() {
    var cardsPerDeck = new LinkedHashMap<String, List<Card>>();
    round
        .get()
        .cards()
        .forEach(card ->
            cardsPerDeck
                .computeIfAbsent(RoundViewModel.breadcrumb(card), key -> new ArrayList<>())
                .add(card));
    return cardsPerDeck.values().stream()
        .map(cards ->
            new CoveredDeck(
                RoundViewModel.categoryPath(cards.getFirst()),
                cards.getFirst().deck(),
                shell.count("count.card", cards.size())))
        .toList();
  }

  public ObservableBooleanValue againHighlighted() {
    return highlight.on(AGAIN);
  }

  public ObservableBooleanValue changeMaterialsHighlighted() {
    return highlight.on(CHANGE_MATERIALS);
  }

  public ObservableBooleanValue mainMenuHighlighted() {
    return highlight.on(MAIN_MENU);
  }

  public ObservableStringValue modeTitle() {
    return shell.text("summary.mode");
  }

  public ObservableStringValue cardsTitle() {
    return shell.text("summary.cards");
  }

  public ObservableStringValue timeTitle() {
    return shell.text("summary.time");
  }

  public ObservableStringValue decksTitle() {
    return shell.text("summary.decks");
  }

  public ObservableStringValue againText() {
    return Bindings.createStringBinding(
        () -> shell.format(againLabel()), shell.languageProperty(), round);
  }

  public ObservableStringValue changeMaterialsText() {
    return shell.text("summary.changeMaterials");
  }

  public ObservableStringValue mainMenuText() {
    return shell.text("summary.mainMenu");
  }

  public String againKey() {
    return AGAIN_KEY;
  }

  public String changeMaterialsKey() {
    return CHANGE_MATERIALS_KEY;
  }

  public String mainMenuKey() {
    return MAIN_MENU_KEY;
  }

  private String againLabel() {
    return round.get().mode() == Mode.REVIEW ? "summary.again" : "summary.newQuiz";
  }
}
