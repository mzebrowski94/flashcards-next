package dev.projectf.viewmodel.shell;

import dev.projectf.core.library.Card;
import dev.projectf.core.round.Round;
import java.util.List;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ObservableValue;

public final class RoundViewModel {

  private final ShellViewModel shell;
  private final ReadOnlyObjectWrapper<List<String>> questions =
      new ReadOnlyObjectWrapper<>(List.of());

  public RoundViewModel(ShellViewModel shell) {
    this.shell = shell;
  }

  public void start(Round round) {
    questions.set(round.cards().stream().map(Card::question).toList());
    shell.open(Screen.ROUND);
  }

  public ObservableValue<List<String>> questions() {
    return questions.getReadOnlyProperty();
  }
}
