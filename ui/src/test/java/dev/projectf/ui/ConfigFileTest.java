package dev.projectf.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.projectf.core.config.ConfigException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
}
