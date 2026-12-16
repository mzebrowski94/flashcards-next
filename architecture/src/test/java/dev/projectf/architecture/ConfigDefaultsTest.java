package dev.projectf.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import dev.projectf.core.config.ConfigBinder;
import dev.projectf.core.config.ConfigException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

final class ConfigDefaultsTest {

  private static final String SUFFIX = "Config";
  private static final String DEFAULT_FILE = SUFFIX + ".properties";
  private static final Path RESOURCES = Path.of("src", "main", "resources");

  @Test
  void everyConfigRecordBindsAgainstItsDefaultFile() {
    List<Class<? extends Record>> records = configRecords();
    List<String> problems = new ArrayList<>();
    for (Class<? extends Record> type : records) {
      try {
        ConfigBinder.bind(type, new Properties());
      } catch (ConfigException e) {
        problems.add(
            type.getName()
                + ": "
                + e.getMessage()
                + "; make its default file hold exactly one key per record component");
      }
    }

    assertThat(records).extracting(Class::getSimpleName).isNotEmpty();
    assertThat(problems).withFailMessage("%s", String.join("\n", problems)).isEmpty();
  }

  @Test
  void everyConfigRecordBindsBackFromWhatTheInverseWrites() throws ConfigException {
    List<Class<? extends Record>> records = configRecords();
    List<String> problems = new ArrayList<>();
    for (Class<? extends Record> type : records) {
      Record config = ConfigBinder.bind(type, new Properties());
      Properties written = new Properties();
      written.putAll(ConfigBinder.properties(config));
      Record bound = ConfigBinder.bind(type, written);
      if (!bound.equals(config)) {
        problems.add(
            type.getName()
                + ": "
                + config
                + " was written as "
                + written
                + " and bound as "
                + bound
                + "; make ConfigBinder.properties spell each value as ConfigBinder.bind reads it");
      }
    }

    assertThat(records).extracting(Class::getSimpleName).contains("ModelConfig");
    assertThat(problems).withFailMessage("%s", String.join("\n", problems)).isEmpty();
  }

  @Test
  void everyConfigDefaultFileBelongsToAConfigRecord() throws IOException {
    Set<String> records =
        configRecords().stream().map(Class::getName).collect(Collectors.toUnmodifiableSet());
    List<String> orphans = new ArrayList<>();
    for (Path file : defaultFiles()) {
      String name = file.toString().replace('\\', '/');
      String type = name.substring(0, name.length() - ".properties".length()).replace('/', '.');
      if (!records.contains(type)) {
        orphans.add(
            name
                + " has no record "
                + type
                + "; delete the file or add the record its keys belong to");
      }
    }

    assertThat(orphans).withFailMessage("%s", String.join("\n", orphans)).isEmpty();
  }

  private static List<Class<? extends Record>> configRecords() {
    return new ClassFileImporter()
        .importPackages(ProjectCode.BASE_PACKAGE).stream()
            .filter(ProjectCode::isMainCode)
            .filter(JavaClass::isRecord)
            .filter(javaClass -> javaClass.getSimpleName().endsWith(SUFFIX))
            .map(javaClass -> javaClass.reflect().asSubclass(Record.class))
            .sorted(Comparator.comparing(Class::getName))
            .collect(Collectors.toList());
  }

  private static List<Path> defaultFiles() throws IOException {
    List<Path> files = new ArrayList<>();
    try (Stream<Path> modules = Files.list(RepositoryRoot.path())) {
      for (Path resources : modules.map(module -> module.resolve(RESOURCES)).toList()) {
        if (Files.isDirectory(resources)) {
          try (Stream<Path> walk = Files.walk(resources)) {
            walk.filter(file -> file.getFileName().toString().endsWith(DEFAULT_FILE))
                .map(resources::relativize)
                .forEach(files::add);
          }
        }
      }
    }
    return files;
  }
}
