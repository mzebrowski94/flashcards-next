package dev.projectf.ui;

import static dev.projectf.viewmodel.shell.Screen.HOME;
import static dev.projectf.viewmodel.shell.Screen.ROUND;
import static dev.projectf.viewmodel.shell.Screen.ROUND_SUMMARY;
import static dev.projectf.viewmodel.shell.Screen.SESSION_SETUP;
import static dev.projectf.viewmodel.shell.Screen.SETTINGS;

import atlantafx.base.theme.NordDark;
import atlantafx.base.theme.NordLight;
import dev.projectf.core.config.ConfigBinder;
import dev.projectf.core.config.ConfigException;
import dev.projectf.core.library.CardFormat;
import dev.projectf.core.library.DemoLibrary;
import dev.projectf.core.library.LibraryScanner;
import dev.projectf.core.model.CredentialStore;
import dev.projectf.core.model.MissingKeyException;
import dev.projectf.core.model.Model;
import dev.projectf.core.model.ModelConfig;
import dev.projectf.model.Models;
import dev.projectf.ui.fx.FxLibraryChooser;
import dev.projectf.ui.fx.FxSystemColourScheme;
import dev.projectf.ui.fx.FxUiThread;
import dev.projectf.ui.shell.HomeView;
import dev.projectf.ui.shell.RoundSummaryView;
import dev.projectf.ui.shell.RoundView;
import dev.projectf.ui.shell.SessionSetupView;
import dev.projectf.ui.shell.SettingsView;
import dev.projectf.ui.shell.ShellView;
import dev.projectf.viewmodel.shell.AiPanelViewModel;
import dev.projectf.viewmodel.shell.ColourMode;
import dev.projectf.viewmodel.shell.HomeViewModel;
import dev.projectf.viewmodel.shell.RoundSummaryViewModel;
import dev.projectf.viewmodel.shell.RoundViewModel;
import dev.projectf.viewmodel.shell.SessionSetupViewModel;
import dev.projectf.viewmodel.shell.SettingsViewModel;
import dev.projectf.viewmodel.shell.ShellViewModel;
import dev.projectf.viewmodel.shell.StateStore;
import dev.projectf.viewmodel.shell.WindowPlacement;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Random;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Function;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.css.PseudoClass;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.jspecify.annotations.Nullable;

public final class App extends Application {

  private static final double WIDTH = 1440;
  private static final double HEIGHT = 900;
  private static final double MIN_WIDTH = 1040;
  private static final double MIN_HEIGHT = 720;
  private static final double MAX_SCREEN_SHARE = 0.85;
  private static final PseudoClass DARK = PseudoClass.getPseudoClass("dark");

  private final StateStore store;
  private final ConfigFile config;
  private final CredentialStore keys;
  private final Function<String, @Nullable String> environment;
  private final Models models;
  private @Nullable Stage stage;
  private @Nullable ShellViewModel shell;
  private Rectangle2D normalBounds = Rectangle2D.EMPTY;
  private boolean keystrokeHandled;

  public App() {
    this(
        StateFile.location(
            System.getProperty("os.name"),
            System.getenv(),
            Path.of(System.getProperty("user.home"))));
  }

  private App(Path stateFile) {
    this(
        new StateFile(stateFile),
        new ConfigFile(stateFile.resolveSibling(ConfigFile.FILE_NAME)),
        WindowsCredentialStore.forSystem(System.getProperty("os.name")),
        System::getenv);
  }

  App(
      StateStore store,
      ConfigFile config,
      CredentialStore keys,
      Function<String, @Nullable String> environment) {
    this.store = store;
    this.config = config;
    this.keys = keys;
    this.environment = environment;
    this.models = new Models(keys, environment);
  }

  @Override
  public void start(Stage stage) {
    ShellViewModel viewModel =
        new ShellViewModel(Locale.getDefault(), new FxSystemColourScheme(), Platform::exit, store);
    this.stage = stage;
    shell = viewModel;
    FxLibraryChooser chooser = new FxLibraryChooser(stage);
    Clock clock = Clock.systemUTC();
    RoundSummaryViewModel summary = new RoundSummaryViewModel(viewModel, clock);
    FxUiThread uiThread = new FxUiThread();
    Executor background = Executors.newVirtualThreadPerTaskExecutor();
    Model sessionModel = Model.none();
    String configProblem = "";
    String unreadProblem = "";
    ModelConfig.Provider missingKey = null;
    ModelConfig modelConfig;
    try {
      modelConfig = ConfigBinder.bind(ModelConfig.class, config.load());
    } catch (ConfigException e) {
      modelConfig = defaultModelConfig();
      unreadProblem = Objects.requireNonNullElse(e.getMessage(), e.toString());
      configProblem = config.path() + ": " + e.getMessage();
    }
    try {
      if (unreadProblem.isEmpty()) {
        modelConfig.check();
        sessionModel = models.of(modelConfig);
      }
    } catch (ConfigException e) {
      configProblem = config.path() + ": " + e.getMessage();
    } catch (MissingKeyException e) {
      missingKey = e.provider();
    }
    AiPanelViewModel ai =
        new AiPanelViewModel(viewModel, sessionModel, Model.mock(), uiThread, background, clock);
    RoundViewModel round = new RoundViewModel(viewModel, clock, summary, ai);
    SessionSetupViewModel sessionSetup =
        new SessionSetupViewModel(
            viewModel,
            LibraryScanner.fileTree(CardFormat.provisional(), Locale.getDefault()),
            chooser,
            uiThread,
            background,
            new Random(),
            round);
    HomeViewModel home =
        new HomeViewModel(
            viewModel,
            sessionSetup,
            chooser,
            Path.of(System.getProperty("user.home")),
            DemoLibrary.bundled());
    if (!configProblem.isEmpty()) {
      home.warnModelConfig(configProblem);
    }
    if (missingKey != null) {
      home.warnMissingKey(missingKey);
    }
    SettingsViewModel settings =
        new SettingsViewModel(
            viewModel,
            home,
            ai,
            saved -> config.write(ConfigBinder.properties(saved)),
            keys,
            environment,
            saved -> {
              try {
                return models.of(saved);
              } catch (MissingKeyException e) {
                home.warnMissingKey(e.provider());
                return Model.none();
              }
            },
            models::catalog,
            uiThread,
            background,
            modelConfig);
    if (!unreadProblem.isEmpty()) {
      settings.warnUnreadFile(config.path(), unreadProblem);
    }
    viewModel.declareShortcuts(HOME, home.shortcuts());
    viewModel.declareShortcuts(SETTINGS, settings.shortcuts());
    viewModel.declareShortcuts(SESSION_SETUP, sessionSetup.shortcuts());
    Parent root =
        new ShellView(
                viewModel,
                Map.of(
                    HOME,
                    new HomeView(home).root(),
                    SESSION_SETUP,
                    new SessionSetupView(sessionSetup).root(),
                    ROUND,
                    new RoundView(round).root(),
                    ROUND_SUMMARY,
                    new RoundSummaryView(summary).root(),
                    SETTINGS,
                    new SettingsView(settings).root()))
            .root();
    Rectangle2D screen = Screen.getPrimary().getVisualBounds();
    Scene scene =
        new Scene(
            root,
            Math.min(WIDTH, screen.getWidth() * MAX_SCREEN_SHARE),
            Math.min(HEIGHT, screen.getHeight() * MAX_SCREEN_SHARE));
    scene
        .getStylesheets()
        .add(Objects.requireNonNull(App.class.getResource("app.css")).toExternalForm());
    scene.addEventFilter(
        KeyEvent.KEY_PRESSED,
        event -> {
          keystrokeHandled = viewModel.press(pressedKeys(event), typing(scene));
          if (keystrokeHandled) {
            event.consume();
          }
        });
    scene.addEventFilter(
        KeyEvent.KEY_TYPED,
        event -> {
          String character = event.getCharacter();
          if (keystrokeHandled
              || (KeyCode.getKeyCode(character) == null
                  && viewModel.press(character, typing(scene)))) {
            keystrokeHandled = false;
            event.consume();
          }
        });
    scene.addEventFilter(KeyEvent.KEY_RELEASED, event -> keystrokeHandled = false);
    viewModel.colourModeProperty().subscribe(mode -> applyColourMode(root, mode));
    stage.titleProperty().bind(viewModel.appName());
    stage.setMinWidth(MIN_WIDTH);
    stage.setMinHeight(MIN_HEIGHT);
    stage.setScene(scene);
    place(stage, viewModel.window());
    stage.show();
  }

  @Override
  public void stop() {
    if (stage != null && shell != null && !normalBounds.equals(Rectangle2D.EMPTY)) {
      shell.rememberWindow(
          new WindowPlacement(
              normalBounds.getMinX(),
              normalBounds.getMinY(),
              normalBounds.getWidth(),
              normalBounds.getHeight(),
              stage.isMaximized()));
    }
  }

  private void place(Stage stage, @Nullable WindowPlacement window) {
    if (window == null || Screen.getScreensForRectangle(bounds(window)).isEmpty()) {
      stage.centerOnScreen();
    } else {
      stage.setX(window.x());
      stage.setY(window.y());
    }
    if (window != null) {
      stage.setWidth(Math.max(MIN_WIDTH, window.width()));
      stage.setHeight(Math.max(MIN_HEIGHT, window.height()));
      stage.setMaximized(window.maximised());
      normalBounds = bounds(window);
    }
    stage.setOnShown(event -> {
      if (!stage.isMaximized()) {
        normalBounds = bounds(stage);
      }
    });
    for (ReadOnlyDoubleProperty edge :
        List.of(
            stage.xProperty(), stage.yProperty(), stage.widthProperty(), stage.heightProperty())) {
      edge.subscribe(() -> {
        if (!stage.isMaximized()) {
          normalBounds = bounds(stage);
        }
      });
    }
  }

  private static Rectangle2D bounds(WindowPlacement window) {
    return new Rectangle2D(window.x(), window.y(), window.width(), window.height());
  }

  private static Rectangle2D bounds(Stage stage) {
    return new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight());
  }

  private static String pressedKeys(KeyEvent event) {
    return (event.isControlDown() ? "Ctrl+" : "")
        + (event.isShiftDown() ? "Shift+" : "")
        + (event.isAltDown() ? "Alt+" : "")
        + (event.getCode() == KeyCode.COMMA ? "," : event.getCode().getName());
  }

  private static ModelConfig defaultModelConfig() {
    try {
      return ConfigBinder.bind(ModelConfig.class, new Properties());
    } catch (ConfigException e) {
      throw new IllegalStateException("The bundled Model defaults do not bind", e);
    }
  }

  private static boolean typing(Scene scene) {
    return scene.getFocusOwner() instanceof TextInputControl;
  }

  private static void applyColourMode(Parent root, ColourMode mode) {
    boolean dark = mode == ColourMode.DARK;
    Application.setUserAgentStylesheet(
        (dark ? new NordDark() : new NordLight()).getUserAgentStylesheet());
    root.pseudoClassStateChanged(DARK, dark);
  }
}
