package dev.projectf.viewmodel.shell;

import dev.projectf.core.library.Card;
import dev.projectf.core.round.Mode;
import dev.projectf.core.round.Round;
import java.util.List;
import java.util.stream.Stream;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.ObjectBinding;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableDoubleValue;
import javafx.beans.value.ObservableStringValue;

public final class RoundViewModel {

  private static final String NEXT_KEY = "Space";
  private static final String PREVIOUS_KEY = "Left";
  private static final String END_KEY = "Esc";
  private static final String CONFIRM_KEY = "Enter";
  private static final String BREADCRUMB_SEPARATOR = " › ";
  private static final Card NO_CARD = new Card("", "", "", List.of());

  private final ShellViewModel shell;
  private final ReadOnlyObjectWrapper<List<Card>> cards = new ReadOnlyObjectWrapper<>(List.of());
  private final ReadOnlyIntegerWrapper index = new ReadOnlyIntegerWrapper();
  private final ReadOnlyBooleanWrapper revealed = new ReadOnlyBooleanWrapper();
  private final ReadOnlyBooleanWrapper confirming = new ReadOnlyBooleanWrapper();
  private final ObjectBinding<Card> card;

  public RoundViewModel(ShellViewModel shell) {
    this.shell = shell;
    card =
        Bindings.createObjectBinding(
            () -> cards.get().isEmpty() ? NO_CARD : cards.get().get(index.get()), cards, index);
    shell.declareShortcuts(Screen.ROUND, roundShortcuts());
    shell.declareBack(Screen.ROUND, this::askToEnd);
  }

  public void start(Round round) {
    closeConfirmation();
    index.set(0);
    revealed.set(false);
    cards.set(round.cards());
    shell.declareTitle(
        Screen.ROUND, round.mode() == Mode.REVIEW ? "screen.review.title" : "screen.quiz.title");
    shell.open(Screen.ROUND);
  }

  public void next() {
    if (cards.get().isEmpty()) {
      return;
    }
    if (!revealed.get()) {
      revealed.set(true);
    } else if (index.get() < cards.get().size() - 1) {
      revealed.set(false);
      index.set(index.get() + 1);
    } else {
      shell.open(Screen.ROUND_SUMMARY);
    }
  }

  public void previous() {
    if (index.get() > 0) {
      index.set(index.get() - 1);
      revealed.set(true);
    }
  }

  public void askToEnd() {
    confirming.set(true);
    shell.declareShortcuts(
        Screen.ROUND,
        List.of(
            new Shortcut(List.of(CONFIRM_KEY), "round.end", this::end),
            new Shortcut(List.of(END_KEY), "round.cancel", this::cancelEnd)));
  }

  public void end() {
    closeConfirmation();
    shell.previous();
  }

  public void cancelEnd() {
    closeConfirmation();
  }

  public ObservableStringValue position() {
    return Bindings.createStringBinding(
        () -> shell.format("round.position", index.get() + 1, cards.get().size()),
        shell.languageProperty(),
        index,
        cards);
  }

  public ObservableDoubleValue progress() {
    return Bindings.createDoubleBinding(
        () -> cards.get().isEmpty() ? 0 : (index.get() + 1) / (double) cards.get().size(),
        index,
        cards);
  }

  public ObservableStringValue breadcrumb() {
    return Bindings.createStringBinding(
        () ->
            String.join(
                BREADCRUMB_SEPARATOR,
                Stream.concat(card.get().categoryPath().stream(), Stream.of(card.get().deck()))
                    .toList()),
        card);
  }

  public ObservableStringValue question() {
    return Bindings.createStringBinding(() -> card.get().question(), card);
  }

  public ObservableStringValue answer() {
    return Bindings.createStringBinding(() -> card.get().answer(), card);
  }

  public ObservableBooleanValue revealed() {
    return revealed.getReadOnlyProperty();
  }

  public ObservableBooleanValue previousDisabled() {
    return index.isEqualTo(0);
  }

  public ObservableBooleanValue confirming() {
    return confirming.getReadOnlyProperty();
  }

  public ObservableStringValue nextText() {
    return Bindings.createStringBinding(
        () -> shell.format(revealed.get() ? "round.nextCard" : "round.showAnswer"),
        shell.languageProperty(),
        revealed);
  }

  public ObservableStringValue answerHint() {
    return shell.text("round.answerHint");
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
    return List.of(
        new Shortcut(List.of(NEXT_KEY, "Enter", "Right"), "round.advance", this::next),
        new Shortcut(List.of(PREVIOUS_KEY), "round.previous", this::previous),
        new Shortcut(List.of(END_KEY), "round.end", this::askToEnd));
  }

  private void closeConfirmation() {
    confirming.set(false);
    shell.declareShortcuts(Screen.ROUND, roundShortcuts());
  }
}
