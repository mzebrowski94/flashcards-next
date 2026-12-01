package dev.projectf.ui;

import static dev.projectf.viewmodel.shell.Screen.HOME;
import static dev.projectf.viewmodel.shell.Screen.SESSION_SETUP;

import atlantafx.base.theme.NordDark;
import atlantafx.base.theme.NordLight;
import dev.projectf.ui.fx.FxLibraryChooser;
import dev.projectf.ui.fx.FxSystemColourScheme;
import dev.projectf.ui.shell.HomeView;
import dev.projectf.ui.shell.SessionSetupView;
import dev.projectf.ui.shell.ShellView;
import dev.projectf.viewmodel.shell.ColourMode;
import dev.projectf.viewmodel.shell.HomeViewModel;
import dev.projectf.viewmodel.shell.SessionSetupViewModel;
import dev.projectf.viewmodel.shell.ShellViewModel;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Screen;
import javafx.stage.Stage;

public final class App extends Application {

  private static final double WIDTH = 1200;
  private static final double HEIGHT = 760;
  private static final double MIN_WIDTH = 960;
  private static final double MIN_HEIGHT = 640;
  private static final double MAX_SCREEN_SHARE = 0.85;
  private static final PseudoClass DARK = PseudoClass.getPseudoClass("dark");

  @Override
  public void start(Stage stage) {
    ShellViewModel viewModel =
        new ShellViewModel(Locale.getDefault(), new FxSystemColourScheme(), Platform::exit);
    SessionSetupViewModel sessionSetup = new SessionSetupViewModel(viewModel);
    HomeViewModel home =
        new HomeViewModel(
            viewModel,
            sessionSetup,
            new FxLibraryChooser(stage),
            Path.of(System.getProperty("user.home")));
    viewModel.declareShortcuts(HOME, home.shortcuts());
    Parent root =
        new ShellView(
                viewModel,
                Map.of(
                    HOME,
                    new HomeView(home).root(),
                    SESSION_SETUP,
                    new SessionSetupView(sessionSetup).root()))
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
          if (viewModel.press(pressedKeys(event), typing(scene))) {
            event.consume();
          }
        });
    scene.addEventFilter(
        KeyEvent.KEY_TYPED,
        event -> {
          String character = event.getCharacter();
          if (KeyCode.getKeyCode(character) == null && viewModel.press(character, typing(scene))) {
            event.consume();
          }
        });
    viewModel.colourModeProperty().subscribe(mode -> applyColourMode(root, mode));
    stage.titleProperty().bind(viewModel.appName());
    stage.setMinWidth(MIN_WIDTH);
    stage.setMinHeight(MIN_HEIGHT);
    stage.setScene(scene);
    stage.centerOnScreen();
    stage.show();
  }

  private static String pressedKeys(KeyEvent event) {
    return (event.isControlDown() ? "Ctrl+" : "")
        + (event.isShiftDown() ? "Shift+" : "")
        + (event.isAltDown() ? "Alt+" : "")
        + event.getCode().getName();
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
