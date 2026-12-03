package dev.projectf.ui;

import static org.assertj.core.api.Assertions.assertThat;

import dev.projectf.core.round.Mode;
import dev.projectf.viewmodel.shell.ColourMode;
import dev.projectf.viewmodel.shell.Language;
import dev.projectf.viewmodel.shell.Session;
import dev.projectf.viewmodel.shell.StoredState;
import dev.projectf.viewmodel.shell.WindowPlacement;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class StateFileTest {

  @TempDir Path directory;

  @Test
  void everyStoredValueSurvivesARoundTrip() {
    StoredState state =
        new StoredState(
            Language.POLISH,
            ColourMode.DARK,
            new WindowPlacement(-1280.5, 40, 1100, 700, true),
            new Session(
                directory.resolve("notes ąę"),
                List.of(Path.of("Java", "Memory.md"), Path.of("Mixed.md")),
                Mode.QUIZ,
                true,
                37,
                true,
                12),
            130,
            Language.ENGLISH);
    StateFile file = new StateFile(directory.resolve("Flashcards").resolve("state.properties"));

    file.save(state);

    assertThat(new StateFile(directory.resolve("Flashcards").resolve("state.properties")).load())
        .isEqualTo(state);
  }

  @Test
  void aFileWrittenBeforeHintsKeepsItsSessionWithHintsOffAndFourWords() throws IOException {
    Path path = directory.resolve("state.properties");
    Files.writeString(
        path,
        """
        session.library=notes
        session.deck.0=Java.md
        session.mode=QUIZ
        session.shuffle=true
        session.quizCount=7
        """);

    assertThat(new StateFile(path).load().session())
        .isEqualTo(
            new Session(
                Path.of("notes"), List.of(Path.of("Java.md")), Mode.QUIZ, true, 7, false, 4));
  }

  @Test
  void aMissingFileGivesTheDefaults() {
    assertThat(new StateFile(directory.resolve("state.properties")).load())
        .isEqualTo(StoredState.NONE);
  }

  @Test
  void aCorruptFileGivesTheDefaults() throws IOException {
    Path path = directory.resolve("state.properties");
    List<StoredState> loaded = new ArrayList<>();

    for (String content :
        List.of(
            "language=KLINGON\n",
            "colourMode=DARK\nwindow.width=wide\n",
            "language=POLISH\nsession.library=notes\nsession.mode=REVIEW\n",
            "language=POLISH\nbroken=\\u12\n",
            "language=POLISH\nzoom=large\n")) {
      Files.writeString(path, content);
      loaded.add(new StateFile(path).load());
    }

    assertThat(loaded).extracting(state -> state.equals(StoredState.NONE)).containsOnly(true);
  }

  @Test
  void theFileLivesInTheAppDataDirectoryOnWindowsAndTheXdgConfigElsewhere() {
    Path home = Path.of("home");

    assertThat(
            List.of(
                StateFile.location("Windows 11", Map.of("APPDATA", "roaming"), home),
                StateFile.location("Linux", Map.of("XDG_CONFIG_HOME", "xdg"), home),
                StateFile.location("Mac OS X", Map.of(), home)))
        .extracting(Path::toString)
        .containsExactly(
            Path.of("roaming", "Flashcards", "state.properties").toString(),
            Path.of("xdg", "flashcards", "state.properties").toString(),
            Path.of("home", ".config", "flashcards", "state.properties").toString());
  }
}
