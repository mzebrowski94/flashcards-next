package dev.projectf.viewmodel.shell;

import dev.projectf.core.round.Mode;
import java.nio.file.Path;
import java.util.List;

public record Session(
    Path library,
    List<Path> decks,
    Mode mode,
    boolean shuffle,
    int quizCount,
    boolean hints,
    int hintWords) {

  public static final int DEFAULT_HINT_WORDS = 4;

  public Session {
    decks = List.copyOf(decks);
  }
}
