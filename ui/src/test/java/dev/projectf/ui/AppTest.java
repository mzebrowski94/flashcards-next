package dev.projectf.ui;

import static org.assertj.core.api.Assertions.assertThat;

import atlantafx.base.theme.NordDark;
import atlantafx.base.theme.NordLight;
import java.nio.file.Path;
import javafx.application.Application;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

@ExtendWith(ApplicationExtension.class)
final class AppTest {

  @TempDir Path stateDirectory;

  @Start
  void start(Stage stage) {
    new App(new StateFile(stateDirectory.resolve("state.properties"))).start(stage);
  }

  @Test
  void showsTheShellWithTheNordTheme(FxRobot robot) {
    Label appName = robot.lookup("#app-name").queryAs(Label.class);

    assertThat(appName.isVisible()).isTrue();
    assertThat(appName.getScene().getWindow().isShowing()).isTrue();
    assertThat(robot.lookup("#back").queryButton().isVisible()).isFalse();
    assertThat(Application.getUserAgentStylesheet())
        .isIn(new NordLight().getUserAgentStylesheet(), new NordDark().getUserAgentStylesheet());
  }

  @Test
  void clickingAFlagSwitchesTheLanguageLive(FxRobot robot) {
    Label appName = robot.lookup("#app-name").queryAs(Label.class);
    Label title = robot.lookup("#screen-title").queryAs(Label.class);

    robot.clickOn("#english");

    assertThat(appName.getText()).isEqualTo("Flashcards");
    assertThat(title.getText()).isEqualTo("Home");

    robot.clickOn("#polish");

    assertThat(appName.getText()).isEqualTo("Fiszki");
    assertThat(title.getText()).isEqualTo("Menu główne");
  }

  @Test
  void f1OpensTheShortcutOverlayAndEscClosesIt(FxRobot robot) {
    Node overlay = robot.lookup("#shortcut-overlay").query();

    robot.type(KeyCode.F1);

    assertThat(overlay.isVisible()).isTrue();

    robot.type(KeyCode.ESCAPE);

    assertThat(overlay.isVisible()).isFalse();

    robot.clickOn("#help");

    assertThat(overlay.isVisible()).isTrue();
  }

  @Test
  void ctrlLSwitchesTheLanguage(FxRobot robot) {
    Label appName = robot.lookup("#app-name").queryAs(Label.class);
    String before = appName.getText();

    robot.press(KeyCode.CONTROL).type(KeyCode.L).release(KeyCode.CONTROL);

    assertThat(appName.getText()).isNotEqualTo(before);
  }

  @Test
  void clickingTheMoonAndTheSunSwitchesTheColourModeLive(FxRobot robot) {
    robot.clickOn("#dark-mode");

    assertThat(Application.getUserAgentStylesheet())
        .isEqualTo(new NordDark().getUserAgentStylesheet());

    robot.clickOn("#light-mode");

    assertThat(Application.getUserAgentStylesheet())
        .isEqualTo(new NordLight().getUserAgentStylesheet());
  }
}
