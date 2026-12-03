package dev.projectf.viewmodel.shell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.projectf.core.library.Card;
import dev.projectf.core.model.Model;
import dev.projectf.core.round.Mode;
import dev.projectf.core.round.Round;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

final class RoundViewModelTest {

  private static final Card MEMORY =
      new Card("What is the heap?", "Shared memory", "Memory", List.of("Java", "JVM"));
  private static final Card LISTS =
      new Card("What is a list?", "An ordered collection", "Collections", List.of("Java"));
  private static final Card MIXED = new Card("What is a card?", "A question", "Mixed", List.of());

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
  private final List<Seen> seen = new ArrayList<>();

  @Test
  void eachPressRevealsTheAnswerThenGoesToTheNextCardAndTheLastAnswerOffersFinish() {
    start(Mode.REVIEW, MEMORY, LISTS);
    see();

    press("Space");
    press("Enter");
    press("Right");

    assertThat(seen)
        .extracting(Seen::question, Seen::answerShown, Seen::nextText)
        .containsExactly(
            tuple("What is the heap?", false, "Show answer"),
            tuple("What is the heap?", true, "Next card"),
            tuple("What is a list?", false, "Show answer"),
            tuple("What is a list?", true, "Finish"));
  }

  @Test
  void withHintsOffNoPressShowsAHint() {
    start(Mode.REVIEW, MEMORY);
    see();

    press("Space");

    assertThat(seen)
        .extracting(Seen::answerShown, Seen::hintShown, Seen::answerHint)
        .containsExactly(
            tuple(false, false, "Press to show the answer"),
            tuple(true, false, "Press to show the answer"));
  }

  @Test
  void withHintsEachAnswerShowsItsHintFirstAndFinishComesAfterTheWholeLastAnswer() {
    startWithHints(MEMORY, LISTS);
    see();

    for (int step = 0; step < 5; step++) {
      press("Space");
    }

    assertThat(seen)
        .extracting(
            Seen::question, Seen::answerShown, Seen::hintShown, Seen::answerHint, Seen::nextText)
        .containsExactly(
            tuple("What is the heap?", false, false, "Press to show the hint", "Show hint"),
            tuple("What is the heap?", true, true, "Press to show the hint", "Show answer"),
            tuple("What is the heap?", true, false, "Press to show the hint", "Next card"),
            tuple("What is a list?", false, false, "Press to show the hint", "Show hint"),
            tuple("What is a list?", true, true, "Press to show the hint", "Show answer"),
            tuple("What is a list?", true, false, "Press to show the hint", "Finish"));
    assertThat(round.hintWords().get()).isEqualTo(2);
  }

  @Test
  void withHintsGoingBackShowsThePreviousWholeAnswerAndTheHintTextFollowsTheLanguage() {
    startWithHints(MEMORY, LISTS);
    round.next();
    round.next();
    round.next();
    round.next();
    shell.selectLanguage(Language.POLISH);
    see();

    press("Left");
    round.next();
    see();

    assertThat(seen)
        .extracting(Seen::question, Seen::hintShown, Seen::answerHint, Seen::nextText)
        .containsExactly(
            tuple("What is a list?", true, "Naciśnij, aby zobaczyć podpowiedź", "Pokaż odpowiedź"),
            tuple(
                "What is the heap?", false, "Naciśnij, aby zobaczyć podpowiedź", "Następna karta"),
            tuple(
                "What is a list?", false, "Naciśnij, aby zobaczyć podpowiedź", "Pokaż podpowiedź"));
  }

  @Test
  void againKeepsTheHints() {
    startWithHints(MEMORY);
    for (int step = 0; step < 3; step++) {
      press("Space");
    }

    press("1");

    assertThat(List.of(round.nextText().get(), String.valueOf(round.hintWords().get())))
        .extracting(String::valueOf)
        .containsExactly("Show hint", "2");
  }

  @Test
  void finishFollowsTheLanguageAndGoingBackOffersTheNextCardAgain() {
    start(Mode.REVIEW, MEMORY, LISTS);
    round.next();
    round.next();
    round.next();

    shell.selectLanguage(Language.POLISH);
    String finish = round.nextText().get();
    press("Left");

    assertThat(List.of(finish, round.nextText().get()))
        .extracting(String::valueOf)
        .containsExactly("Zakończ", "Następna karta");
  }

  @Test
  void plusAndMinusZoomInStepsAndStopAtTheLimitsWithTheButtonDisabled() {
    start(Mode.REVIEW, MEMORY);
    List<Zoom> zooms = new ArrayList<>();
    zooms.add(zoom());

    press("+");
    zooms.add(zoom());
    for (int press = 0; press < 12; press++) {
      press("+");
    }
    zooms.add(zoom());
    for (int press = 0; press < 12; press++) {
      press("-");
    }
    zooms.add(zoom());
    for (int press = 0; press < 3; press++) {
      press("-");
    }
    zooms.add(zoom());

    assertThat(zooms)
        .extracting(Zoom::level, Zoom::outDisabled, Zoom::inDisabled)
        .containsExactly(
            tuple("100%", false, false),
            tuple("110%", false, false),
            tuple("200%", false, true),
            tuple("80%", false, false),
            tuple("70%", true, false));
  }

  @Test
  void theZoomControlsAndKeysAreOnTheRoundScreenOnly() {
    List<Boolean> shown = new ArrayList<>();
    shown.add(shell.zoomVisible().get());
    shell.open(Screen.SESSION_SETUP);
    shell.press("+", false);
    shown.add(shell.zoomVisible().get());
    String outsideTheRound = shell.zoomText().get();
    round.start(() -> new Round(Mode.REVIEW, List.of(MEMORY)), false, 4, false);
    shown.add(shell.zoomVisible().get());
    press("Space");
    press("Space");
    shown.add(shell.zoomVisible().get());

    assertThat(shown).extracting(Boolean::booleanValue).containsExactly(false, false, true, false);
    assertThat(outsideTheRound).isEqualTo("100%");
  }

  @Test
  void goingBackShowsThePreviousCardWithItsAnswer() {
    start(Mode.REVIEW, MEMORY, LISTS);
    round.next();
    round.next();
    see();

    press("Left");
    press("Space");

    assertThat(seen)
        .extracting(Seen::question, Seen::answerShown, Seen::previousDisabled)
        .containsExactly(
            tuple("What is a list?", false, false),
            tuple("What is the heap?", true, true),
            tuple("What is a list?", false, false));
  }

  @Test
  void goingBackOnTheFirstCardDoesNothing() {
    start(Mode.REVIEW, MEMORY, LISTS);
    see();

    press("Left");
    round.next();
    press("Left");

    assertThat(seen)
        .extracting(Seen::position, Seen::question, Seen::answerShown)
        .containsExactly(
            tuple("Card 1 of 2", "What is the heap?", false),
            tuple("Card 1 of 2", "What is the heap?", false),
            tuple("Card 1 of 2", "What is the heap?", true));
  }

  @Test
  void thePositionTheBreadcrumbAndTheProgressFollowTheCard() {
    start(Mode.REVIEW, MEMORY, LISTS, MIXED, MEMORY);
    see();

    for (int press = 0; press < 3; press++) {
      round.next();
      round.next();
      see();
    }

    assertThat(seen)
        .extracting(Seen::position, Seen::breadcrumb, Seen::progress)
        .containsExactly(
            tuple("Card 1 of 4", "Java › JVM › Memory", 0.25),
            tuple("Card 2 of 4", "Java › Collections", 0.5),
            tuple("Card 3 of 4", "Mixed", 0.75),
            tuple("Card 4 of 4", "Java › JVM › Memory", 1.0));
  }

  @Test
  void thePositionFollowsTheLanguage() {
    start(Mode.REVIEW, MEMORY, LISTS);

    shell.selectLanguage(Language.POLISH);

    assertThat(round.position().get()).isEqualTo("Karta 1 z 2");
  }

  @Test
  void theTitleNamesTheMode() {
    start(Mode.REVIEW, MEMORY);
    String review = shell.screenTitle().get();
    start(Mode.QUIZ, MEMORY);

    assertThat(List.of(review, shell.screenTitle().get()))
        .extracting(String::valueOf)
        .containsExactly("Review", "Quiz");
  }

  @Test
  void escAsksFirstAndEnterEndsTheRoundBackOnSessionSetup() {
    start(Mode.REVIEW, MEMORY, LISTS);

    press("Esc");

    assertThat(round.confirming().get()).isTrue();
    assertThat(shell.screenTitle().get()).isEqualTo("Review");

    press("Space");
    press("Enter");

    assertThat(round.confirming().get()).isFalse();
    assertThat(shell.screenTitle().get()).isEqualTo("New session");
  }

  @Test
  void theConfirmationHighlightStartsOnEndRoundAndTheArrowsStopAtTheEnds() {
    start(Mode.REVIEW, MEMORY, LISTS);
    press("Esc");
    List<String> highlighted = new ArrayList<>(List.of(confirmationHighlight()));

    for (String key : List.of("Left", "Left", "Right", "Right")) {
      press(key);
      highlighted.add(confirmationHighlight());
    }

    assertThat(highlighted)
        .extracting(Function.identity())
        .containsExactly("End round", "Cancel", "Cancel", "End round", "End round");
  }

  @Test
  void enterOnAHighlightedCancelGoesOnWithTheRoundAndTheNextAskStartsOnEndRound() {
    start(Mode.REVIEW, MEMORY, LISTS);
    press("Esc");
    press("Left");

    press("Enter");

    assertThat(round.confirming().get()).isFalse();
    assertThat(shell.screenTitle().get()).isEqualTo("Review");
    assertThat(round.position().get()).isEqualTo("Card 1 of 2");

    press("Esc");

    assertThat(confirmationHighlight()).isEqualTo("End round");
  }

  @Test
  void escInTheConfirmationCancelsAndTheRoundGoesOn() {
    start(Mode.REVIEW, MEMORY, LISTS);
    press("Esc");

    press("Esc");
    press("Space");

    assertThat(round.confirming().get()).isFalse();
    assertThat(shell.screenTitle().get()).isEqualTo("Review");
    assertThat(round.revealed().get()).isTrue();
  }

  @Test
  void theBackButtonAsksToo() {
    start(Mode.QUIZ, MEMORY);

    shell.back();

    assertThat(round.confirming().get()).isTrue();
    assertThat(shell.screenTitle().get()).isEqualTo("Quiz");
  }

  @Test
  void theOverlayListsTheConfirmationKeysWhileItAsks() {
    start(Mode.REVIEW, MEMORY);
    press("Esc");
    shell.openOverlay();

    assertThat(shell.overlayHints().getValue())
        .extracting(ShortcutHint::keys, ShortcutHint::label)
        .endsWith(
            tuple(List.of("Left", "Right"), "Move the highlight"),
            tuple(List.of("Enter"), "Run the highlighted choice"),
            tuple(List.of("Esc"), "Cancel"));

    shell.closeOverlay();
    press("Esc");

    assertThat(shell.overlayHints().getValue())
        .extracting(ShortcutHint::keys, ShortcutHint::label)
        .endsWith(
            tuple(
                List.of("Space", "Enter", "Right"),
                "Show the hint or the answer, then the next card"),
            tuple(List.of("Left"), "Previous"),
            tuple(List.of("0"), "Collapse or expand the AI panel"),
            tuple(List.of("1"), "Ask"),
            tuple(List.of("2"), "Translate"),
            tuple(List.of("3"), "Mnemonic"),
            tuple(List.of("4"), "Condense"),
            tuple(List.of("5"), "Voice answer"),
            tuple(List.of("Shift+2"), "Switch the language of the Translation"),
            tuple(List.of("T"), "Next tab"),
            tuple(List.of("X"), "Cancel the AI requests"),
            tuple(List.of("Enter"), "Send the Follow-up"),
            tuple(List.of("-"), "Smaller text"),
            tuple(List.of("+"), "Larger text"),
            tuple(List.of("Esc"), "End round"));
  }

  @Test
  void thePressAfterTheLastAnswerShowsTheRoundSummary() {
    start(Mode.REVIEW, MEMORY, LISTS);
    press("Space");
    press("Space");
    press("Space");

    assertThat(shell.screenTitle().get()).isEqualTo("Review");

    press("Space");

    assertThat(shell.screenTitle().get()).isEqualTo("Round summary");
  }

  @Test
  void aNewRoundStartsAtItsFirstQuestion() {
    start(Mode.REVIEW, MEMORY, LISTS);
    press("Space");
    press("Space");
    press("Esc");
    press("Enter");

    start(Mode.QUIZ, MIXED);
    seen.clear();
    see();

    assertThat(seen)
        .extracting(Seen::position, Seen::question, Seen::answerShown)
        .containsExactly(tuple("Card 1 of 1", "What is a card?", false));
  }

  private String confirmationHighlight() {
    return Stream.of(
            Map.entry("Cancel", round.cancelHighlighted()),
            Map.entry("End round", round.endHighlighted()))
        .filter(choice -> choice.getValue().get())
        .map(Map.Entry::getKey)
        .collect(Collectors.joining(", "));
  }

  private void start(Mode mode, Card... cards) {
    shell.open(Screen.SESSION_SETUP);
    round.start(() -> new Round(mode, List.of(cards)), false, 4, false);
  }

  private void startWithHints(Card... cards) {
    shell.open(Screen.SESSION_SETUP);
    round.start(() -> new Round(Mode.REVIEW, List.of(cards)), true, 2, false);
  }

  private void press(String keys) {
    shell.press(keys, false);
    see();
  }

  private void see() {
    seen.add(
        new Seen(
            round.position().get(),
            round.breadcrumb().get(),
            round.progress().get(),
            round.question().get(),
            round.revealed().get(),
            round.hintShown().get(),
            round.answerHint().get(),
            round.nextText().get(),
            round.previousDisabled().get()));
  }

  private Zoom zoom() {
    return new Zoom(
        shell.zoomText().get(), shell.zoomOutDisabled().get(), shell.zoomInDisabled().get());
  }

  private record Zoom(String level, boolean outDisabled, boolean inDisabled) {}

  private record Seen(
      String position,
      String breadcrumb,
      double progress,
      String question,
      boolean answerShown,
      boolean hintShown,
      String answerHint,
      String nextText,
      boolean previousDisabled) {}
}
