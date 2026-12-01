package dev.projectf.ui;

import atlantafx.base.theme.NordDark;
import atlantafx.base.theme.NordLight;
import dev.projectf.ui.fx.FxSystemColourScheme;
import dev.projectf.ui.shell.ShellView;
import dev.projectf.viewmodel.shell.ColourMode;
import dev.projectf.viewmodel.shell.ShellViewModel;
import java.util.Locale;
import java.util.Objects;
import javafx.application.Application;
import javafx.css.PseudoClass;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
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
    ShellViewModel viewModel = new ShellViewModel(Locale.getDefault(), new FxSystemColourScheme());
    Parent root = new ShellView(viewModel).root();
    Rectangle2D screen = Screen.getPrimary().getVisualBounds();
    Scene scene =
        new Scene(
            root,
            Math.min(WIDTH, screen.getWidth() * MAX_SCREEN_SHARE),
            Math.min(HEIGHT, screen.getHeight() * MAX_SCREEN_SHARE));
    scene
        .getStylesheets()
        .add(Objects.requireNonNull(App.class.getResource("app.css")).toExternalForm());
    scene
        .getAccelerators()
        .put(
            new KeyCodeCombination(KeyCode.L, KeyCombination.SHORTCUT_DOWN),
            viewModel::toggleLanguage);
    scene
        .getAccelerators()
        .put(
            new KeyCodeCombination(KeyCode.D, KeyCombination.SHORTCUT_DOWN),
            viewModel::toggleColourMode);
    viewModel.colourModeProperty().subscribe(mode -> applyColourMode(root, mode));
    stage.titleProperty().bind(viewModel.appName());
    stage.setMinWidth(MIN_WIDTH);
    stage.setMinHeight(MIN_HEIGHT);
    stage.setScene(scene);
    stage.centerOnScreen();
    stage.show();
  }

  private static void applyColourMode(Parent root, ColourMode mode) {
    boolean dark = mode == ColourMode.DARK;
    Application.setUserAgentStylesheet(
        (dark ? new NordDark() : new NordLight()).getUserAgentStylesheet());
    root.pseudoClassStateChanged(DARK, dark);
  }
}
