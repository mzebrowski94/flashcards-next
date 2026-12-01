package dev.projectf.viewmodel.shell;

import dev.projectf.core.round.Mode;
import dev.projectf.core.round.Round;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ObservableStringValue;
import javafx.beans.value.ObservableValue;

public final class RoundSummaryViewModel {

  private static final String AGAIN_KEY = "1";
  private static final String CHANGE_MATERIALS_KEY = "2";
  private static final String MAIN_MENU_KEY = "3";

  private final ShellViewModel shell;
  private final ReadOnlyObjectWrapper<Round> round =
      new ReadOnlyObjectWrapper<>(new Round(Mode.REVIEW, List.of()));
  private final ReadOnlyObjectWrapper<Duration> taken = new ReadOnlyObjectWrapper<>(Duration.ZERO);
  private Runnable nextRound = () -> {};

  public RoundSummaryViewModel(ShellViewModel shell) {
    this.shell = shell;
    shell.declareBack(Screen.ROUND_SUMMARY, this::mainMenu);
  }

  void show(Round finished, Duration roundTime, Runnable nextRound) {
    round.set(finished);
    taken.set(roundTime);
    this.nextRound = nextRound;
    shell.declareShortcuts(
        Screen.ROUND_SUMMARY,
        List.of(
            new Shortcut(List.of(AGAIN_KEY, "Enter", "R"), againLabel(), this::again),
            new Shortcut(
                List.of(CHANGE_MATERIALS_KEY), "summary.changeMaterials", this::changeMaterials),
            new Shortcut(List.of(MAIN_MENU_KEY, "Esc"), "summary.mainMenu", this::mainMenu)));
    shell.open(Screen.ROUND_SUMMARY);
  }

  public void again() {
    nextRound.run();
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

  public ObservableValue<List<String>> decks() {
    return Bindings.createObjectBinding(
        () -> round.get().cards().stream().map(RoundViewModel::breadcrumb).distinct().toList(),
        round);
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
