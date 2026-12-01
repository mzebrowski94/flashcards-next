package dev.projectf.ui.fx;

import dev.projectf.viewmodel.shell.LibraryChooser;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import javafx.stage.DirectoryChooser;
import javafx.stage.Window;

public final class FxLibraryChooser implements LibraryChooser {

  private final Window owner;

  public FxLibraryChooser(Window owner) {
    this.owner = owner;
  }

  @Override
  public Optional<Path> choose(String title, Path startFolder) {
    DirectoryChooser chooser = new DirectoryChooser();
    chooser.setTitle(title);
    if (Files.isDirectory(startFolder)) {
      chooser.setInitialDirectory(startFolder.toFile());
    }
    return Optional.ofNullable(chooser.showDialog(owner)).map(File::toPath);
  }
}
