package dev.projectf.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.projectf.core.config.ConfigException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class ConfigFileTest {

  @TempDir Path directory;

  @Test
  void aMissingFileOverridesNothing() throws ConfigException {
    assertThat(new ConfigFile(directory.resolve("config.properties")).load()).isEmpty();
  }

  @Test
  void theFileGivesItsKeys() throws IOException, ConfigException {
    Path file = directory.resolve("config.properties");
    Files.writeString(file, "model.provider=mock\n");

    assertThat(new ConfigFile(file).load()).containsEntry("model.provider", "mock");
  }

  @Test
  void anUnreadableFileFails() throws IOException {
    Path file = directory.resolve("config.properties");
    Files.writeString(file, "model.provider=\\u12\n");

    assertThatThrownBy(() -> new ConfigFile(file).load())
        .isInstanceOf(ConfigException.class)
        .hasMessageStartingWith("Cannot read the file: ");
  }

  @Test
  void aHandEditedFileKeepsItsCommentsOrderAndOtherKeys() throws IOException, ConfigException {
    Path file = directory.resolve("config.properties");
    Files.write(
        file,
        List.of(
            "# My Model",
            "other.colour = red",
            "model.provider=mock",
            "",
            "! the address",
            "model.endpoint=",
            "model.name=old",
            "model.timeout=60s",
            "other.label=long \\",
            "    text"));

    new ConfigFile(file).write(modelLines());

    assertThat(Files.readAllLines(file))
        .extracting(line -> line)
        .containsExactly(
            "# My Model",
            "other.colour = red",
            "model.provider=ollama",
            "",
            "! the address",
            "model.endpoint=",
            "model.name=qwen3.5:9b",
            "model.timeout=120s",
            "other.label=long \\",
            "    text");
  }

  @Test
  void anUnknownModelKeyGoesAndAMissingOneIsAppended() throws IOException, ConfigException {
    Path file = directory.resolve("config.properties");
    Files.write(
        file,
        List.of(
            "model.provider=mock",
            "model.colour=blue",
            "model.endpoint=",
            "model.timeout=60s",
            "modelling=kept"));

    new ConfigFile(file).write(modelLines());

    assertThat(Files.readAllLines(file))
        .extracting(line -> line)
        .containsExactly(
            "model.provider=ollama",
            "model.endpoint=",
            "model.timeout=120s",
            "modelling=kept",
            "model.name=qwen3.5:9b");
  }

  @Test
  void aWrittenValueLoadsBackAsItWas() throws ConfigException {
    ConfigFile config = new ConfigFile(directory.resolve("new").resolve("config.properties"));
    SequencedMap<String, String> lines = new LinkedHashMap<>();
    lines.put("model.name", " back\\slash\nand C:\\Models");

    config.write(lines);

    assertThat(config.load()).containsEntry("model.name", " back\\slash\nand C:\\Models");
  }

  @Test
  void aReadOnlyFileFailsWithItsPathAndIsUnchanged() throws IOException {
    Path file = directory.resolve("config.properties");
    Files.writeString(file, "model.provider=mock\n");
    assertThat(file.toFile().setReadOnly()).isTrue();

    assertThatThrownBy(() -> new ConfigFile(file).write(modelLines()))
        .isInstanceOf(ConfigException.class)
        .hasMessageStartingWith("Cannot write " + file + ": ");
    assertThat(Files.readString(file)).isEqualTo("model.provider=mock\n");
    assertThat(file.toFile().setWritable(true)).isTrue();
  }

  private static SequencedMap<String, String> modelLines() {
    SequencedMap<String, String> lines = new LinkedHashMap<>();
    lines.put("model.provider", "ollama");
    lines.put("model.endpoint", "");
    lines.put("model.name", "qwen3.5:9b");
    lines.put("model.timeout", "120s");
    return lines;
  }
}
