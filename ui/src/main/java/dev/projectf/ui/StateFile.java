package dev.projectf.ui;

import dev.projectf.core.round.Mode;
import dev.projectf.viewmodel.shell.ColourMode;
import dev.projectf.viewmodel.shell.Language;
import dev.projectf.viewmodel.shell.Session;
import dev.projectf.viewmodel.shell.StateStore;
import dev.projectf.viewmodel.shell.StoredState;
import dev.projectf.viewmodel.shell.WindowPlacement;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import org.jspecify.annotations.Nullable;

final class StateFile implements StateStore {

  private static final System.Logger LOGGER = System.getLogger(StateFile.class.getName());
  private static final String FILE_NAME = "state.properties";
  private static final String LANGUAGE = "language";
  private static final String COLOUR_MODE = "colourMode";
  private static final String ZOOM = "zoom";
  private static final String TRANSLATION_TARGET = "translationTarget";
  private static final String WINDOW = "window.";
  private static final String SESSION = "session.";
  private static final String DECK = SESSION + "deck.";

  private final Path file;

  StateFile(Path file) {
    this.file = file;
  }

  static Path location(String osName, Map<String, String> environment, Path userHome) {
    String appData = environment.get("APPDATA");
    if (osName.toLowerCase(Locale.ROOT).startsWith("windows") && appData != null) {
      return Path.of(appData, "Flashcards", FILE_NAME);
    }
    String configHome = environment.get("XDG_CONFIG_HOME");
    Path config =
        configHome == null || configHome.isEmpty()
            ? userHome.resolve(".config")
            : Path.of(configHome);
    return config.resolve("flashcards").resolve(FILE_NAME);
  }

  @Override
  public StoredState load() {
    if (!Files.isRegularFile(file)) {
      return StoredState.NONE;
    }
    Properties properties = new Properties();
    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
      properties.load(reader);
      return new StoredState(
          has(properties, LANGUAGE) ? Language.valueOf(required(properties, LANGUAGE)) : null,
          has(properties, COLOUR_MODE)
              ? ColourMode.valueOf(required(properties, COLOUR_MODE))
              : null,
          window(properties),
          session(properties),
          has(properties, ZOOM) ? Integer.valueOf(required(properties, ZOOM)) : null,
          has(properties, TRANSLATION_TARGET)
              ? Language.valueOf(required(properties, TRANSLATION_TARGET))
              : null);
    } catch (IOException | IllegalArgumentException e) {
      return StoredState.NONE;
    }
  }

  @Override
  public void save(StoredState state) {
    Properties properties = new Properties();
    if (state.language() != null) {
      properties.setProperty(LANGUAGE, state.language().name());
    }
    if (state.colourMode() != null) {
      properties.setProperty(COLOUR_MODE, state.colourMode().name());
    }
    if (state.zoomPercent() != null) {
      properties.setProperty(ZOOM, String.valueOf(state.zoomPercent()));
    }
    if (state.translationTarget() != null) {
      properties.setProperty(TRANSLATION_TARGET, state.translationTarget().name());
    }
    WindowPlacement window = state.window();
    if (window != null) {
      properties.setProperty(WINDOW + "x", String.valueOf(window.x()));
      properties.setProperty(WINDOW + "y", String.valueOf(window.y()));
      properties.setProperty(WINDOW + "width", String.valueOf(window.width()));
      properties.setProperty(WINDOW + "height", String.valueOf(window.height()));
      properties.setProperty(WINDOW + "maximised", String.valueOf(window.maximised()));
    }
    Session session = state.session();
    if (session != null) {
      properties.setProperty(SESSION + "library", session.library().toString());
      for (int index = 0; index < session.decks().size(); index++) {
        properties.setProperty(DECK + index, session.decks().get(index).toString());
      }
      properties.setProperty(SESSION + "mode", session.mode().name());
      properties.setProperty(SESSION + "shuffle", String.valueOf(session.shuffle()));
      properties.setProperty(SESSION + "quizCount", String.valueOf(session.quizCount()));
      properties.setProperty(SESSION + "hints", String.valueOf(session.hints()));
      properties.setProperty(SESSION + "hintWords", String.valueOf(session.hintWords()));
    }
    try {
      Files.createDirectories(file.toAbsolutePath().getParent());
      try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
        properties.store(writer, null);
      }
    } catch (IOException e) {
      LOGGER.log(System.Logger.Level.WARNING, "Could not save " + file, e);
    }
  }

  private static @Nullable WindowPlacement window(Properties properties) {
    if (!has(properties, WINDOW + "width")) {
      return null;
    }
    return new WindowPlacement(
        number(properties, WINDOW + "x"),
        number(properties, WINDOW + "y"),
        number(properties, WINDOW + "width"),
        number(properties, WINDOW + "height"),
        bool(properties, WINDOW + "maximised"));
  }

  private static @Nullable Session session(Properties properties) {
    if (!has(properties, SESSION + "library")) {
      return null;
    }
    List<Path> decks = new ArrayList<>();
    for (int index = 0; has(properties, DECK + index); index++) {
      decks.add(Path.of(required(properties, DECK + index)));
    }
    return new Session(
        Path.of(required(properties, SESSION + "library")),
        decks,
        Mode.valueOf(required(properties, SESSION + "mode")),
        bool(properties, SESSION + "shuffle"),
        Integer.parseInt(required(properties, SESSION + "quizCount")),
        has(properties, SESSION + "hints") && bool(properties, SESSION + "hints"),
        has(properties, SESSION + "hintWords")
            ? Integer.parseInt(required(properties, SESSION + "hintWords"))
            : Session.DEFAULT_HINT_WORDS);
  }

  private static boolean has(Properties properties, String key) {
    return properties.getProperty(key) != null;
  }

  private static String required(Properties properties, String key) {
    String value = properties.getProperty(key);
    if (value == null) {
      throw new IllegalArgumentException("Missing " + key);
    }
    return value;
  }

  private static double number(Properties properties, String key) {
    double value = Double.parseDouble(required(properties, key));
    if (!Double.isFinite(value)) {
      throw new IllegalArgumentException("Not a finite " + key);
    }
    return value;
  }

  private static boolean bool(Properties properties, String key) {
    String value = required(properties, key);
    if (!value.equals("true") && !value.equals("false")) {
      throw new IllegalArgumentException("Not a boolean " + key);
    }
    return Boolean.parseBoolean(value);
  }
}
