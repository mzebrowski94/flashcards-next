package dev.projectf.ui;

import dev.projectf.core.config.ConfigException;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.SequencedMap;
import java.util.Set;
import org.jspecify.annotations.Nullable;

final class ConfigFile {

  static final String FILE_NAME = "config.properties";

  private final Path file;

  ConfigFile(Path file) {
    this.file = file;
  }

  Path path() {
    return file;
  }

  Properties load() throws ConfigException {
    Properties properties = new Properties();
    if (!Files.exists(file)) {
      return properties;
    }
    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
      properties.load(reader);
    } catch (IOException | IllegalArgumentException e) {
      throw new ConfigException("Cannot read the file: " + e.getMessage());
    }
    return properties;
  }

  void write(SequencedMap<String, String> lines) throws ConfigException {
    Path target = file.toAbsolutePath();
    @Nullable Path temporary = null;
    try {
      if (Files.exists(target) && !Files.isWritable(target)) {
        throw new IOException("the file is read-only");
      }
      List<String> text = edited(lines);
      Files.createDirectories(target.getParent());
      temporary = Files.createTempFile(target.getParent(), FILE_NAME, ".tmp");
      Files.write(temporary, text, StandardCharsets.UTF_8);
      Files.move(
          temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    } catch (IOException | IllegalArgumentException e) {
      delete(temporary, e);
      throw new ConfigException("Cannot write " + file + ": " + e.getMessage());
    }
  }

  private List<String> edited(SequencedMap<String, String> lines) throws IOException {
    Set<String> prefixes = new HashSet<>();
    for (String key : lines.keySet()) {
      int dot = key.indexOf('.');
      if (dot > 0) {
        prefixes.add(key.substring(0, dot + 1));
      }
    }
    List<String> text = new ArrayList<>();
    Set<String> written = new HashSet<>();
    List<String> entry = new ArrayList<>();
    List<String> existing =
        Files.exists(file) ? Files.readAllLines(file, StandardCharsets.UTF_8) : List.of();
    for (String line : existing) {
      entry.add(line);
      if (!comment(entry.getFirst()) && continues(line)) {
        continue;
      }
      String key = key(entry);
      if (key == null) {
        text.addAll(entry);
      } else if (lines.containsKey(key)) {
        if (written.add(key)) {
          text.add(line(key, lines.get(key)));
        }
      } else if (prefixes.stream().noneMatch(key::startsWith)) {
        text.addAll(entry);
      }
      entry.clear();
    }
    text.addAll(entry);
    lines.forEach((key, value) -> {
      if (!written.contains(key)) {
        text.add(line(key, value));
      }
    });
    return text;
  }

  private static boolean comment(String line) {
    String start = line.stripLeading();
    return start.isEmpty() || start.startsWith("#") || start.startsWith("!");
  }

  private static boolean continues(String line) {
    int backslashes = 0;
    for (int index = line.length() - 1; index >= 0 && line.charAt(index) == '\\'; index--) {
      backslashes++;
    }
    return backslashes % 2 == 1;
  }

  private static @Nullable String key(List<String> entry) throws IOException {
    if (comment(entry.getFirst())) {
      return null;
    }
    Properties properties = new Properties();
    properties.load(new StringReader(String.join("\n", entry)));
    return properties.stringPropertyNames().stream().findFirst().orElse(null);
  }

  private static String line(String key, String value) {
    StringBuilder line = new StringBuilder(key).append('=');
    for (int index = 0; index < value.length(); index++) {
      char character = value.charAt(index);
      switch (character) {
        case '\\' -> line.append("\\\\");
        case '\n' -> line.append("\\n");
        case '\r' -> line.append("\\r");
        case '\t' -> line.append("\\t");
        case '\f' -> line.append("\\f");
        case ' ' -> line.append(index == 0 ? "\\ " : " ");
        default -> line.append(character);
      }
    }
    return line.toString();
  }

  private static void delete(@Nullable Path temporary, Exception failure) {
    if (temporary == null) {
      return;
    }
    try {
      Files.deleteIfExists(temporary);
    } catch (IOException e) {
      failure.addSuppressed(e);
    }
  }
}
