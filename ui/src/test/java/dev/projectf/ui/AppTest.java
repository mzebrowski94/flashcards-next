package dev.projectf.ui;

import static org.assertj.core.api.Assertions.assertThat;

import atlantafx.base.theme.NordDark;
import atlantafx.base.theme.NordLight;
import dev.projectf.viewmodel.shell.TreeRowViewModel;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javafx.application.Application;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

@ExtendWith(ApplicationExtension.class)
final class AppTest {

  @TempDir Path stateDirectory;

  @Start
  void start(Stage stage) throws IOException {
    Path library = stateDirectory.resolve("library");
    Files.createDirectories(library.resolve("Java"));
    Files.writeString(library.resolve("Java/Collections.md"), "1. **What is a List?**\nOrdered.\n");
    Files.writeString(library.resolve("Mixed.md"), "1. **What is a Set?**\nUnique.\n");
    Properties state = new Properties();
    state.setProperty("session.library", library.toString());
    state.setProperty("session.mode", "REVIEW");
    state.setProperty("session.shuffle", "false");
    state.setProperty("session.quizCount", "20");
    Path file = stateDirectory.resolve("state.properties");
    try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
      state.store(writer, null);
    }
    new App(new StateFile(file)).start(stage);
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

  @Test
  void spaceChecksAndUnchecksTheFocusedTreeRow(FxRobot robot) throws TimeoutException {
    TreeView<TreeRowViewModel> tree = openSessionSetup(robot);
    robot.clickOn("Mixed");
    robot.type(KeyCode.UP);

    robot.type(KeyCode.SPACE);

    assertThat(focusedRow(tree).name()).isEqualTo("Collections");
    assertThat(focusedRow(tree).checked().get()).isTrue();

    robot.type(KeyCode.SPACE);

    assertThat(focusedRow(tree).checked().get()).isFalse();
  }

  @Test
  void rightAndLeftMoveBetweenTheTreeAndTheModePanel(FxRobot robot) throws TimeoutException {
    TreeView<TreeRowViewModel> tree = openSessionSetup(robot);
    Node modes = robot.lookup("#mode-panel").query();

    assertThat(tree.isFocused()).isTrue();

    robot.type(KeyCode.DOWN);
    robot.type(KeyCode.RIGHT);

    assertThat(modes.isFocusWithin()).isTrue();

    robot.type(KeyCode.DOWN, KeyCode.DOWN, KeyCode.DOWN);

    assertThat(robot.lookup("#quiz-count").query().isFocused()).isTrue();

    robot.type(KeyCode.LEFT);

    assertThat(tree.isFocused()).isTrue();
    assertThat(focusedRow(tree).name()).isEqualTo("Collections");
    assertThat(tree.getExpandedItemCount()).isEqualTo(3);
  }

  private static TreeView<TreeRowViewModel> openSessionSetup(FxRobot robot)
      throws TimeoutException {
    robot.type(KeyCode.DIGIT2);
    TreeView<TreeRowViewModel> tree = robot.lookup("#deck-tree").query();
    WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS, () -> tree.getExpandedItemCount() == 3);
    return tree;
  }

  private static TreeRowViewModel focusedRow(TreeView<TreeRowViewModel> tree) {
    TreeItem<TreeRowViewModel> item = tree.getFocusModel().getFocusedItem();
    assertThat(item).isNotNull();
    return item.getValue();
  }
}
