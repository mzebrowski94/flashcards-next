package dev.projectf.viewmodel.shell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.projectf.core.library.Card;
import dev.projectf.core.model.Model;
import dev.projectf.core.round.Mode;
import dev.projectf.core.round.Round;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

final class RoundSummaryViewModelTest {

  private static final Card MEMORY =
      new Card("What is the heap?", "Shared memory", "Memory", List.of("Java", "JVM"));
  private static final Card STACK =
      new Card("What is the stack?", "Per-thread memory", "Memory", List.of("Java", "JVM"));
  private static final Card LISTS =
      new Card("What is a list?", "An ordered collection", "Collections", List.of("Java"));
  private static final Card MIXED = new Card("What is a card?", "A question", "Mixed", List.of());

  private final ShellViewModel shell =
      new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, () -> {});
  private Instant now = Instant.parse("2026-12-01T10:00:00Z");
  private final RoundSummaryViewModel summary = new RoundSummaryViewModel(shell, () -> now);
  private final RoundViewModel round =
      new RoundViewModel(
          shell,
          () -> now,
          summary,
          new AiPanelViewModel(
              shell,
              Model.none(),
              Model.none(),
              Runnable::run,
              Runnable::run,
              () -> Instant.EPOCH));

  @Test
  void theSummaryShowsTheModeTheCardsAndTheTime() {
    start(Mode.REVIEW, MEMORY, LISTS, STACK, MIXED);

    finishAfter(Duration.ofSeconds(83));

    assertThat(shell.screenTitle().get()).isEqualTo("Round summary");
    assertThat(summary)
        .extracting(
            shown -> shown.mode().get(), shown -> shown.cards().get(), shown -> shown.time().get())
        .containsExactly("Review", "4", "01:23");
  }

  @Test
  void eachDeckCoveredShowsItsCategoryPathAndItsCardsInTheOrderTheRoundShowedIt() {
    start(Mode.REVIEW, MEMORY, LISTS, STACK, MIXED);
    finishAfter(Duration.ZERO);
    shell.selectLanguage(Language.POLISH);

    assertThat(summary.decks().getValue())
        .extracting(CoveredDeck::categoryPath, CoveredDeck::name, CoveredDeck::cardCount)
        .containsExactly(
            tuple("Java › JVM", "Memory", "2 karty"),
            tuple("Java", "Collections", "1 karta"),
            tuple("", "Mixed", "1 karta"));
  }

  @Test
  void theTimeCountsWholeMinutesPastAnHour() {
    start(Mode.QUIZ, MEMORY);

    finishAfter(Duration.ofMinutes(75).plusSeconds(3).plusMillis(900));

    assertThat(summary.time().get()).isEqualTo("75:03");
  }

  @Test
  void theFirstButtonNamesTheModeAndFollowsTheLanguage() {
    start(Mode.REVIEW, MEMORY);
    finishAfter(Duration.ZERO);
    String review = summary.againText().get();
    start(Mode.QUIZ, MEMORY);
    finishAfter(Duration.ZERO);
    String quiz = summary.againText().get();
    shell.selectLanguage(Language.POLISH);

    assertThat(List.of(review, quiz, summary.againText().get(), summary.mode().get()))
        .extracting(Function.identity())
        .containsExactly("Again", "New quiz", "Nowy quiz", "Quiz");
  }

  @Test
  void againStartsTheNextRoundAtOnceAtItsFirstCardWithTheTimeFromItsStart() {
    for (String key : List.of("1", "R")) {
      start(Mode.REVIEW, MEMORY, LISTS);
      finishAfter(Duration.ofSeconds(50));

      shell.press(key, false);

      assertThat(round)
          .extracting(
              shown -> shell.screenTitle().get(),
              shown -> shown.position().get(),
              shown -> shown.revealed().get())
          .containsExactly("Review", "Card 1 of 2", false);
      finishAfter(Duration.ofSeconds(7));
      assertThat(summary.time().get()).isEqualTo("00:07");
    }
  }

  @Test
  void enterRightAfterTheSummaryOpensIsIgnoredAndStartsTheNextRoundAfterHalfASecond() {
    start(Mode.QUIZ, MEMORY, LISTS);
    finishAfter(Duration.ZERO);

    shell.press("Enter", false);
    String rightAfter = shell.screenTitle().get();
    now = now.plusMillis(499);
    shell.press("Enter", false);
    String justBefore = shell.screenTitle().get();
    now = now.plusMillis(1);
    shell.press("Enter", false);

    assertThat(List.of(rightAfter, justBefore, shell.screenTitle().get(), round.position().get()))
        .extracting(Function.identity())
        .containsExactly("Round summary", "Round summary", "Quiz", "Card 1 of 2");
  }

  @Test
  void theHighlightStartsOnTheFirstButtonAndTheArrowsStopAtTheEnds() {
    start(Mode.REVIEW, MEMORY);
    finishAfter(Duration.ZERO);
    List<String> highlighted = new ArrayList<>(List.of(highlighted()));

    for (String key : List.of("Right", "Right", "Right", "Left", "Left", "Left")) {
      shell.press(key, false);
      highlighted.add(highlighted());
    }

    assertThat(highlighted)
        .extracting(Function.identity())
        .containsExactly(
            "Again",
            "Change materials",
            "Main menu",
            "Main menu",
            "Change materials",
            "Again",
            "Again");
  }

  @Test
  void enterAfterTheGuardRunsTheHighlightedButton() {
    start(Mode.REVIEW, MEMORY);
    finishAfter(Duration.ZERO);
    shell.press("Right", false);

    shell.press("Enter", false);
    String rightAfter = shell.screenTitle().get();
    now = now.plusMillis(500);
    shell.press("Enter", false);

    assertThat(List.of(rightAfter, shell.screenTitle().get()))
        .extracting(Function.identity())
        .containsExactly("Round summary", "New session");
  }

  @Test
  void theNextSummaryStartsOnTheFirstButtonAgain() {
    start(Mode.QUIZ, MEMORY);
    finishAfter(Duration.ZERO);
    shell.press("Right", false);
    shell.press("Right", false);
    shell.press("1", false);

    finishAfter(Duration.ZERO);

    assertThat(highlighted()).isEqualTo("New quiz");
  }

  @Test
  void endingTheRoundStartedByAgainReturnsToSessionSetup() {
    start(Mode.REVIEW, MEMORY);
    finishAfter(Duration.ZERO);
    shell.press("1", false);

    shell.press("Esc", false);
    shell.press("Enter", false);
    shell.back();

    assertThat(shell.screenTitle().get()).isEqualTo("Home");
  }

  @Test
  void changeMaterialsReturnsToSessionSetupAndItsBackToHome() {
    start(Mode.QUIZ, MEMORY);
    finishAfter(Duration.ZERO);

    shell.press("2", false);
    String afterChange = shell.screenTitle().get();
    shell.back();

    assertThat(List.of(afterChange, shell.screenTitle().get()))
        .extracting(Function.identity())
        .containsExactly("New session", "Home");
  }

  @Test
  void theBackButtonReturnsToSessionSetupAndItsBackToHome() {
    start(Mode.REVIEW, MEMORY);
    finishAfter(Duration.ZERO);

    shell.back();
    String afterBack = shell.screenTitle().get();
    shell.back();

    assertThat(List.of(afterBack, shell.screenTitle().get()))
        .extracting(Function.identity())
        .containsExactly("New session", "Home");
  }

  @Test
  void mainMenuAndEscOpenHome() {
    for (String key : List.of("3", "Esc")) {
      start(Mode.REVIEW, MEMORY);
      finishAfter(Duration.ZERO);

      shell.press(key, false);

      assertThat(shell.screenTitle().get()).isEqualTo("Home");
      assertThat(shell.backVisible().get()).isFalse();
    }
  }

  @Test
  void theOverlayListsTheSummaryKeys() {
    start(Mode.QUIZ, MEMORY);
    finishAfter(Duration.ZERO);

    assertThat(shell.overlayHints().getValue())
        .extracting(ShortcutHint::keys, ShortcutHint::label)
        .endsWith(
            tuple(List.of("1", "R"), "New quiz"),
            tuple(List.of("2"), "Change materials"),
            tuple(List.of("3", "Esc"), "Main menu"),
            tuple(List.of("Left", "Right"), "Move the highlight"),
            tuple(List.of("Enter"), "Run the highlighted choice"));
  }

  private String highlighted() {
    return Stream.of(
            Map.entry(summary.againText().get(), summary.againHighlighted()),
            Map.entry("Change materials", summary.changeMaterialsHighlighted()),
            Map.entry("Main menu", summary.mainMenuHighlighted()))
        .filter(choice -> choice.getValue().get())
        .map(Map.Entry::getKey)
        .collect(Collectors.joining(", "));
  }

  private void start(Mode mode, Card... cards) {
    shell.open(Screen.HOME);
    shell.open(Screen.SESSION_SETUP);
    round.start(() -> new Round(mode, List.of(cards)), false, 4, false);
  }

  private void finishAfter(Duration taken) {
    now = now.plus(taken);
    while (shell.screenProperty().get() == Screen.ROUND) {
      round.next();
    }
  }
}
