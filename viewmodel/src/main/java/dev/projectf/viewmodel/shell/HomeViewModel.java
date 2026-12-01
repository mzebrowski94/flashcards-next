package dev.projectf.viewmodel.shell;

import java.nio.file.Path;
import java.util.List;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableStringValue;

public final class HomeViewModel {

  private static final String NEW_SESSION_KEY = "1";
  private static final String RESUME_KEY = "2";
  private static final String EXIT_KEY = "3";

  private final ShellViewModel shell;
  private final SessionSetupViewModel sessionSetup;
  private final LibraryChooser chooser;
  private final Path startFolder;
  private final ReadOnlyBooleanWrapper resumeDisabled = new ReadOnlyBooleanWrapper(true);

  public HomeViewModel(
      ShellViewModel shell,
      SessionSetupViewModel sessionSetup,
      LibraryChooser chooser,
      Path startFolder) {
    this.shell = shell;
    this.sessionSetup = sessionSetup;
    this.chooser = chooser;
    this.startFolder = startFolder;
  }

  public List<Shortcut> shortcuts() {
    return List.of(
        new Shortcut(List.of(NEW_SESSION_KEY), "home.newSession", this::newSession),
        new Shortcut(List.of(RESUME_KEY), "home.resume", () -> {}),
        new Shortcut(List.of(EXIT_KEY), "home.exit", this::exit));
  }

  public void newSession() {
    chooser
        .choose(shell.text("home.chooserTitle").get(), startFolder)
        .ifPresent(sessionSetup::open);
  }

  public void exit() {
    shell.quit();
  }

  public ObservableBooleanValue resumeDisabled() {
    return resumeDisabled.getReadOnlyProperty();
  }

  public ObservableStringValue resumeReason() {
    return shell.text("home.noSession");
  }

  public ObservableStringValue appName() {
    return shell.appName();
  }

  public ObservableStringValue description() {
    return shell.text("home.description");
  }

  public ObservableStringValue lastSessionTitle() {
    return shell.text("home.lastSession");
  }

  public ObservableStringValue lastSessionText() {
    return shell.text("home.lastSession.none");
  }

  public ObservableStringValue newSessionText() {
    return shell.text("home.newSession");
  }

  public ObservableStringValue resumeText() {
    return shell.text("home.resume");
  }

  public ObservableStringValue exitText() {
    return shell.text("home.exit");
  }

  public String newSessionKey() {
    return NEW_SESSION_KEY;
  }

  public String resumeKey() {
    return RESUME_KEY;
  }

  public String exitKey() {
    return EXIT_KEY;
  }
}
