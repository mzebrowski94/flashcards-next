package dev.projectf.viewmodel.shell;

import java.nio.file.Path;
import java.util.Optional;

/// Asks the user for a Library folder; empty when the user cancels.
public interface LibraryChooser {

  Optional<Path> choose(String title, Path startFolder);
}
