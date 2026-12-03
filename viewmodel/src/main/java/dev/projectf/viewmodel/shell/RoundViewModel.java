package dev.projectf.viewmodel.shell;

import dev.projectf.core.library.Card;
import dev.projectf.core.round.Mode;
import dev.projectf.core.round.Round;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.ObjectBinding;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableDoubleValue;
import javafx.beans.value.ObservableIntegerValue;
import javafx.beans.value.ObservableStringValue;

public final class RoundViewModel {

  private static final String NEXT_KEY = "Space";
  private static final String PREVIOUS_KEY = "Left";
  private static final String END_KEY = "Esc";
  private static final String CONFIRM_KEY = "Enter";
  private static final String BREADCRUMB_SEPARATOR = " › ";
  private static final int CANCEL = 0;
  private static final int END = 1;
  static final Card NO_CARD = new Card("", "", "", List.of());

  private final ShellViewModel shell;
  private final InstantSource clock;
  private final RoundSummaryViewModel summary;
  private final AiPanelViewModel ai;
  private final ReadOnlyObjectWrapper<Round> round =
      new ReadOnlyObjectWrapper<>(new Round(Mode.REVIEW, List.of()));
  private final ReadOnlyIntegerWrapper index = new ReadOnlyIntegerWrapper();
  private final ReadOnlyBooleanWrapper revealed = new ReadOnlyBooleanWrapper();
  private final ReadOnlyBooleanWrapper hintShown = new ReadOnlyBooleanWrapper();
  private final ReadOnlyBooleanWrapper hints = new ReadOnlyBooleanWrapper();
  private final ReadOnlyIntegerWrapper hintWords =
      new ReadOnlyIntegerWrapper(Session.DEFAULT_HINT_WORDS);
  private final ReadOnlyBooleanWrapper confirming = new ReadOnlyBooleanWrapper();
  private final ObjectBinding<Card> card;
  private final Highlight confirmation;
  private Supplier<Round> rounds = round::get;
  private boolean demo;
  private Instant startedAt = Instant.EPOCH;

  public RoundViewModel(
      ShellViewModel shell,
      InstantSource clock,
      RoundSummaryViewModel summary,
      AiPanelViewModel ai) {
    this.shell = shell;
    this.clock = clock;
    this.summary = summary;
    this.ai = ai;
    card =
        Bindings.createObjectBinding(
            () -> round.get().cards().isEmpty() ? NO_CARD : round.get().cards().get(index.get()),
            round,
            index);
    ai.follow(card, revealed.and(hintShown.not()));
    confirmation =
        new Highlight(
            END, List.of(new Highlight.Choice(this::cancelEnd), new Highlight.Choice(this::end)));
    shell.declareShortcuts(Screen.ROUND, roundShortcuts());
    shell.declareBack(Screen.ROUND, this::askToEnd);
  }

  public void start(Supplier<Round> session, boolean withHints, int words, boolean demo) {
    this.demo = demo;
    ai.use(demo);
    hints.set(withHints);
    hintWords.set(words);
    rounds = session;
    Round next = rounds.get();
    closeConfirmation();
    index.set(0);
    revealed.set(false);
    hintShown.set(false);
    round.set(next);
    shell.declareTitle(
        Screen.ROUND, next.mode() == Mode.REVIEW ? "screen.review.title" : "screen.quiz.title");
    startedAt = clock.instant();
    shell.open(Screen.ROUND);
  }

  public void next() {
    if (round.get().cards().isEmpty()) {
      return;
    }
    if (!revealed.get()) {
      revealed.set(true);
      hintShown.set(hints.get());
    } else if (hintShown.get()) {
      hintShown.set(false);
    } else if (index.get() < round.get().cards().size() - 1) {
      revealed.set(false);
      index.set(index.get() + 1);
    } else {
      summary.show(
          round.get(),
          Duration.between(startedAt, clock.instant()),
          () -> start(rounds, hints.get(), hintWords.get(), demo));
    }
  }

  public void previous() {
    if (index.get() > 0) {
      index.set(index.get() - 1);
      revealed.set(true);
      hintShown.set(false);
    }
  }

  public void askToEnd() {
    confirmation.reset();
    confirming.set(true);
    shell.declareShortcuts(
        Screen.ROUND,
        List.of(
            confirmation.arrows("Left", "Right"),
            new Shortcut(List.of(CONFIRM_KEY), "highlight.run", confirmation::run),
            new Shortcut(List.of(END_KEY), "round.cancel", this::cancelEnd)));
  }

  public void end() {
    closeConfirmation();
    shell.previous();
  }

  public void cancelEnd() {
    closeConfirmation();
  }

  public AiPanelViewModel ai() {
    return ai;
  }

  public ObservableStringValue position() {
    return Bindings.createStringBinding(
        () -> shell.format("round.position", index.get() + 1, round.get().cards().size()),
        shell.languageProperty(),
        index,
        round);
  }

  public ObservableDoubleValue progress() {
    return Bindings.createDoubleBinding(
        () ->
            round.get().cards().isEmpty()
                ? 0
                : (index.get() + 1) / (double) round.get().cards().size(),
        index,
        round);
  }

  public ObservableStringValue breadcrumb() {
    return Bindings.createStringBinding(() -> breadcrumb(card.get()), card);
  }

  static String breadcrumb(Card shown) {
    return String.join(
        BREADCRUMB_SEPARATOR,
        Stream.concat(shown.categoryPath().stream(), Stream.of(shown.deck())).toList());
  }

  static String categoryPath(Card shown) {
    return String.join(BREADCRUMB_SEPARATOR, shown.categoryPath());
  }

  public ObservableStringValue question() {
    return Bindings.createStringBinding(() -> card.get().question(), card);
  }

  public ObservableStringValue answer() {
    return Bindings.createStringBinding(() -> card.get().answer(), card);
  }

  public ObservableDoubleValue zoomScale() {
    return shell.zoomScale();
  }

  public ObservableBooleanValue revealed() {
    return revealed.getReadOnlyProperty();
  }

  public ObservableBooleanValue hintShown() {
    return hintShown.getReadOnlyProperty();
  }

  public ObservableIntegerValue hintWords() {
    return hintWords.getReadOnlyProperty();
  }

  public ObservableBooleanValue previousDisabled() {
    return index.isEqualTo(0);
  }

  public ObservableBooleanValue confirming() {
    return confirming.getReadOnlyProperty();
  }

  public ObservableBooleanValue cancelHighlighted() {
    return confirmation.on(CANCEL);
  }

  public ObservableBooleanValue endHighlighted() {
    return confirmation.on(END);
  }

  public ObservableStringValue nextText() {
    return Bindings.createStringBinding(
        () -> shell.format(nextTextKey()),
        shell.languageProperty(),
        revealed,
        hintShown,
        hints,
        index,
        round);
  }

  private String nextTextKey() {
    if (!revealed.get()) {
      return hints.get() ? "round.showHint" : "round.showAnswer";
    }
    if (hintShown.get()) {
      return "round.showAnswer";
    }
    return index.get() == round.get().cards().size() - 1 ? "round.finish" : "round.nextCard";
  }

  public ObservableStringValue answerHint() {
    return Bindings.createStringBinding(
        () -> shell.format(hints.get() ? "round.hintHint" : "round.answerHint"),
        shell.languageProperty(),
        hints);
  }

  public ObservableStringValue previousText() {
    return shell.text("round.previous");
  }

  public ObservableStringValue endText() {
    return shell.text("round.end");
  }

  public ObservableStringValue confirmQuestion() {
    return shell.text("round.confirmQuestion");
  }

  public ObservableStringValue cancelText() {
    return shell.text("round.cancel");
  }

  public String nextKey() {
    return NEXT_KEY;
  }

  public String previousKey() {
    return PREVIOUS_KEY;
  }

  public String endKey() {
    return END_KEY;
  }

  public String confirmKey() {
    return CONFIRM_KEY;
  }

  private List<Shortcut> roundShortcuts() {
    return Stream.of(
            List.of(
                new Shortcut(
                    List.of(NEXT_KEY, "Enter", "Right"),
                    "round.advance",
                    pressed -> next(),
                    () -> !ai.typing(),
                    true),
                new Shortcut(
                    List.of(PREVIOUS_KEY),
                    "round.previous",
                    pressed -> previous(),
                    () -> !ai.typing())),
            ai.shortcuts(),
            List.of(
                new Shortcut(List.of("-"), "shell.zoomOut", shell::zoomOut),
                new Shortcut(List.of("+"), "shell.zoomIn", shell::zoomIn),
                new Shortcut(List.of(END_KEY), "round.end", this::escape)))
        .flatMap(List::stream)
        .toList();
  }

  private void escape() {
    if (ai.inChat()) {
      ai.focusChat(false);
    } else {
      askToEnd();
    }
  }

  private void closeConfirmation() {
    confirming.set(false);
    shell.declareShortcuts(Screen.ROUND, roundShortcuts());
  }
}
