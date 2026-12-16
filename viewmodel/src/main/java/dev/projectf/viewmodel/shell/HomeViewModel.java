package dev.projectf.viewmodel.shell;

import dev.projectf.core.library.DemoLibrary;
import dev.projectf.core.model.ModelConfig;
import dev.projectf.core.round.Mode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableStringValue;
import org.jspecify.annotations.Nullable;

public final class HomeViewModel {

  private static final String NEW_SESSION_KEY = "1";
  private static final String RESUME_KEY = "2";
  private static final String DEMO_KEY = "3";
  private static final String SETTINGS_KEY = "4";
  private static final String EXIT_KEY = "5";
  private static final int NEW_SESSION = 0;
  private static final int RESUME = 1;
  private static final int DEMO = 2;
  private static final int SETTINGS = 3;
  private static final int EXIT = 4;

  private final ShellViewModel shell;
  private final SessionSetupViewModel sessionSetup;
  private final LibraryChooser chooser;
  private final Path startFolder;
  private final DemoLibrary demoLibrary;
  private final Highlight highlight;
  private final ObjectProperty<Supplier<String>> modelConfigProblem =
      new SimpleObjectProperty<>(() -> "");

  public HomeViewModel(
      ShellViewModel shell,
      SessionSetupViewModel sessionSetup,
      LibraryChooser chooser,
      Path startFolder,
      DemoLibrary demoLibrary) {
    this.shell = shell;
    this.sessionSetup = sessionSetup;
    this.chooser = chooser;
    this.startFolder = startFolder;
    this.demoLibrary = demoLibrary;
    highlight =
        new Highlight(
            NEW_SESSION,
            List.of(
                new Highlight.Choice(this::newSession),
                new Highlight.Choice(this::resume, () -> resumable() != null),
                new Highlight.Choice(this::demo),
                new Highlight.Choice(this::settings),
                new Highlight.Choice(this::exit)));
    shell
        .screenProperty()
        .subscribe(screen -> {
          if (screen == Screen.HOME) {
            highlight.reset();
          }
        });
  }

  public List<Shortcut> shortcuts() {
    return List.of(
        new Shortcut(List.of(NEW_SESSION_KEY), "home.newSession", this::newSession),
        new Shortcut(List.of(RESUME_KEY), "home.resume", this::resume),
        new Shortcut(List.of(DEMO_KEY), "home.demo", this::demo),
        new Shortcut(List.of(SETTINGS_KEY), "home.settings", this::settings),
        new Shortcut(List.of(EXIT_KEY), "home.exit", this::exit),
        highlight.arrows("Up", "Down"),
        new Shortcut(List.of("Enter"), "highlight.run", highlight::run));
  }

  public void newSession() {
    chooser
        .choose(shell.text("home.chooserTitle").get(), chooserStart())
        .ifPresent(sessionSetup::open);
  }

  public void resume() {
    Session session = resumable();
    if (session != null) {
      sessionSetup.resume(session);
    }
  }

  public void demo() {
    sessionSetup.openDemo(demoLibrary.copy());
  }

  public void settings() {
    shell.openSettings();
  }

  public void exit() {
    shell.quit();
  }

  public void warnModelConfig(String problem) {
    modelConfigProblem.set(() -> problem);
  }

  public void warnMissingKey(ModelConfig.Provider provider) {
    modelConfigProblem.set(() ->
        shell.format(
            "home.modelConfig.noKey", shell.providerName(provider), provider.keyVariable()));
  }

  public void dismissModelConfigWarning() {
    modelConfigProblem.set(() -> "");
  }

  public ObservableBooleanValue modelConfigWarningShown() {
    return Bindings.createBooleanBinding(
        () -> !modelConfigProblem.get().get().isEmpty(), modelConfigProblem);
  }

  public ObservableStringValue modelConfigWarningTitle() {
    return shell.text("home.modelConfig.title");
  }

  public ObservableStringValue modelConfigWarningText() {
    return shell.text("home.modelConfig.text");
  }

  public ObservableStringValue modelConfigProblem() {
    return Bindings.createStringBinding(
        () -> modelConfigProblem.get().get(), modelConfigProblem, shell.languageProperty());
  }

  public ObservableStringValue dismissText() {
    return shell.text("home.dismiss");
  }

  public ObservableBooleanValue resumeDisabled() {
    return Bindings.createBooleanBinding(
        () -> resumable() == null, shell.stored(), shell.screenProperty());
  }

  public ObservableStringValue resumeReason() {
    return Bindings.createStringBinding(
        () -> {
          Session session = lastSession();
          if (session == null) {
            return shell.format("home.noSession");
          }
          return resumable() == null ? shell.format("home.folderGone", session.library()) : "";
        },
        shell.languageProperty(),
        shell.stored(),
        shell.screenProperty());
  }

  public ObservableBooleanValue newSessionHighlighted() {
    return highlight.on(NEW_SESSION);
  }

  public ObservableBooleanValue resumeHighlighted() {
    return highlight.on(RESUME);
  }

  public ObservableBooleanValue demoHighlighted() {
    return highlight.on(DEMO);
  }

  public ObservableBooleanValue settingsHighlighted() {
    return highlight.on(SETTINGS);
  }

  public ObservableBooleanValue exitHighlighted() {
    return highlight.on(EXIT);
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
    return Bindings.createStringBinding(
        () -> {
          Session session = lastSession();
          if (session == null) {
            return shell.format("home.lastSession.none");
          }
          if (resumable() == null) {
            return shell.format("home.folderGone", session.library());
          }
          return shell.format(
              "home.lastSession.text",
              Objects.requireNonNullElse(session.library().getFileName(), session.library()),
              session.library(),
              shell.format(session.mode() == Mode.REVIEW ? "setup.review" : "setup.quiz"));
        },
        shell.languageProperty(),
        shell.stored(),
        shell.screenProperty());
  }

  public ObservableStringValue newSessionText() {
    return shell.text("home.newSession");
  }

  public ObservableStringValue resumeText() {
    return shell.text("home.resume");
  }

  public ObservableStringValue demoText() {
    return shell.text("home.demo");
  }

  public ObservableStringValue settingsText() {
    return shell.text("home.settings");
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

  public String demoKey() {
    return DEMO_KEY;
  }

  public String settingsKey() {
    return SETTINGS_KEY;
  }

  public String exitKey() {
    return EXIT_KEY;
  }

  private @Nullable Session lastSession() {
    return shell.stored().getValue().session();
  }

  private @Nullable Session resumable() {
    Session session = lastSession();
    return session != null && Files.isDirectory(session.library()) ? session : null;
  }

  private Path chooserStart() {
    Session session = lastSession();
    if (session == null) {
      return startFolder;
    }
    return Objects.requireNonNullElse(session.library().getParent(), session.library());
  }
}
