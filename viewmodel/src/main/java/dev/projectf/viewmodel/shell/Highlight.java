package dev.projectf.viewmodel.shell;

import java.util.List;
import java.util.OptionalInt;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.value.ObservableBooleanValue;

final class Highlight {

  private static final String MOVE_LABEL = "highlight.move";

  private final List<Choice> choices;
  private final int start;
  private final ReadOnlyIntegerWrapper index = new ReadOnlyIntegerWrapper();
  private final List<ObservableBooleanValue> highlighted;

  Highlight(int start, List<Choice> choices) {
    this.choices = List.copyOf(choices);
    this.start = start;
    highlighted =
        IntStream.range(0, this.choices.size())
            .mapToObj(choice -> (ObservableBooleanValue) index.isEqualTo(choice))
            .toList();
    reset();
  }

  void reset() {
    index.set(
        choices.get(start).enabled().getAsBoolean() ? start : nearest(start, 1).orElse(start));
  }

  void run() {
    Choice choice = choices.get(index.get());
    if (choice.enabled().getAsBoolean()) {
      choice.action().run();
    }
  }

  ObservableBooleanValue on(int choice) {
    return highlighted.get(choice);
  }

  Shortcut arrows(String backKey, String forwardKey) {
    return new Shortcut(
        List.of(backKey, forwardKey),
        MOVE_LABEL,
        pressed -> nearest(index.get(), pressed.equals(backKey) ? -1 : 1).ifPresent(index::set));
  }

  private OptionalInt nearest(int from, int step) {
    for (int at = from + step; at >= 0 && at < choices.size(); at += step) {
      if (choices.get(at).enabled().getAsBoolean()) {
        return OptionalInt.of(at);
      }
    }
    return OptionalInt.empty();
  }

  record Choice(Runnable action, BooleanSupplier enabled) {

    Choice(Runnable action) {
      this(action, () -> true);
    }
  }
}
