package dev.projectf.viewmodel.shell;

import java.nio.file.Path;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.value.ObservableStringValue;

public final class SessionSetupViewModel {

  private final ShellViewModel shell;
  private final ReadOnlyStringWrapper libraryPath = new ReadOnlyStringWrapper("");

  public SessionSetupViewModel(ShellViewModel shell) {
    this.shell = shell;
  }

  public void open(Path library) {
    libraryPath.set(library.toString());
    shell.open(Screen.SESSION_SETUP);
  }

  public ObservableStringValue libraryPath() {
    return libraryPath.getReadOnlyProperty();
  }
}
