package dev.projectf.core.library;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

final class BundledDemoLibrary implements DemoLibrary {

  private static final String FOLDER = "demo/";
  private static final List<String> DECK_FILES =
      List.of("Java/Core Java.md", "Best Practices/Clean Code.md");

  @Override
  public Path copy() {
    try {
      Path root = Files.createTempDirectory("projectf-demo-");
      root.toFile().deleteOnExit();
      for (String deckFile : DECK_FILES) {
        Path target = root.resolve(deckFile);
        Path folder = Objects.requireNonNull(target.getParent());
        if (!Files.isDirectory(folder)) {
          Files.createDirectory(folder);
          folder.toFile().deleteOnExit();
        }
        try (InputStream resource =
            Objects.requireNonNull(
                BundledDemoLibrary.class.getResourceAsStream(FOLDER + deckFile), deckFile)) {
          Files.copy(resource, target);
        }
        target.toFile().deleteOnExit();
      }
      return root;
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
