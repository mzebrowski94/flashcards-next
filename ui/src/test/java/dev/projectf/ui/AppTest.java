package dev.projectf.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import atlantafx.base.theme.NordDark;
import atlantafx.base.theme.NordLight;
import dev.projectf.core.model.FakeCredentialStore;
import dev.projectf.viewmodel.shell.TreeRowViewModel;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javafx.application.Application;
import javafx.css.PseudoClass;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.TextFlow;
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
    Files.writeString(
        library.resolve("Java/Collections.md"),
        "1. **What is a List?**\nAn **ordered** collection:\n\n- by index\n- with duplicates\n");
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
    new App(
            new StateFile(file),
            new ConfigFile(stateDirectory.resolve("config.properties")),
            new FakeCredentialStore(),
            name -> null)
        .start(stage);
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
  void ctrlCommaOpensSettingsWithTheActiveLineAndHidesTheGear(FxRobot robot) {
    robot.press(KeyCode.CONTROL).type(KeyCode.COMMA).release(KeyCode.CONTROL);

    assertThat(
            List.of(
                robot.lookup("#settings-active").query().isVisible(),
                robot.lookup("#settings-save").query().isVisible(),
                robot.lookup("#settings").queryButton().isVisible(),
                robot.lookup("#back").queryButton().isVisible()))
        .containsExactly(true, true, false, true);
  }

  @Test
  void aStartWithOllamaAndABlankModelNameShowsTheToastOnHome(FxRobot robot)
      throws IOException, InterruptedException, ExecutionException, TimeoutException {
    Path directory = Files.createDirectories(stateDirectory.resolve("ollama"));
    Path config = directory.resolve("config.properties");
    Files.writeString(config, "model.provider=ollama\nmodel.name=\n");
    Stage stage =
        WaitForAsyncUtils.asyncFx(
                () -> {
                  Stage started = new Stage();
                  new App(
                          new StateFile(directory.resolve("state.properties")),
                          new ConfigFile(config),
                          new FakeCredentialStore(),
                          name -> null)
                      .start(started);
                  return started;
                })
            .get(5, TimeUnit.SECONDS);
    Node home = stage.getScene().getRoot();
    boolean shown = robot.from(home).lookup("#model-config-toast").query().isVisible();
    String problem =
        robot.from(home).lookup("#model-config-problem").queryAs(Label.class).getText();
    robot.interact(stage::close);

    assertThat(shown).isTrue();
    assertThat(problem)
        .isEqualTo(config + ": model.name is blank; the Provider needs the name of a Model");
  }

  @Test
  void aStartWithAnthropicAndNoKeyShowsTheToastOnHome(FxRobot robot)
      throws IOException, InterruptedException, ExecutionException, TimeoutException {
    Path directory = Files.createDirectories(stateDirectory.resolve("anthropic"));
    Path config = directory.resolve("config.properties");
    Files.writeString(config, "model.provider=anthropic\nmodel.name=claude-haiku-5-5\n");
    Stage stage =
        WaitForAsyncUtils.asyncFx(
                () -> {
                  Stage started = new Stage();
                  new App(
                          new StateFile(directory.resolve("state.properties")),
                          new ConfigFile(config),
                          new FakeCredentialStore(),
                          name -> null)
                      .start(started);
                  return started;
                })
            .get(5, TimeUnit.SECONDS);
    Node home = stage.getScene().getRoot();
    boolean shown = robot.from(home).lookup("#model-config-toast").query().isVisible();
    String problem =
        robot.from(home).lookup("#model-config-problem").queryAs(Label.class).getText();
    robot.interact(stage::close);

    assertThat(shown).isTrue();
    assertThat(problem)
        .isIn(
            "No key for Anthropic: save one in Settings or set FLASHCARDS_ANTHROPIC_API_KEY",
            "Brak klucza dla Anthropic: zapisz go w Ustawieniach albo ustaw"
                + " FLASHCARDS_ANTHROPIC_API_KEY");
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

  @Test
  void draggingOverTheAnswerAndCtrlCCopiesItsPlainText(FxRobot robot)
      throws TimeoutException, InterruptedException, ExecutionException {
    openSessionSetup(robot);
    robot.press(KeyCode.CONTROL).type(KeyCode.A).release(KeyCode.CONTROL);
    robot.type(KeyCode.ENTER);
    robot.type(KeyCode.SPACE);
    List<Bounds> rows =
        robot.lookup(".answer-flow").queryAllAs(TextFlow.class).stream()
            .map(flow -> flow.localToScreen(flow.getLayoutBounds()))
            .sorted(Comparator.comparingDouble(Bounds::getMinY))
            .toList();
    Bounds first = rows.getFirst();
    Bounds last = rows.getLast();

    robot
        .drag(new Point2D(first.getMinX() + 1, first.getMinY() + 4), MouseButton.PRIMARY)
        .moveTo(new Point2D(last.getMaxX() - 1, last.getMaxY() - 4))
        .drop();
    robot.press(KeyCode.CONTROL).type(KeyCode.C).release(KeyCode.CONTROL);

    assertThat(rows).hasSize(3);
    assertThat(
            WaitForAsyncUtils.asyncFx(() -> Clipboard.getSystemClipboard().getString())
                .get(5, TimeUnit.SECONDS))
        .isEqualTo("An ordered collection:\n• by index\n• with duplicates");
    assertThat(
            robot
                .from(robot.lookup("#round-answer").queryAll())
                .lookup(".text-selection")
                .queryAllAs(javafx.scene.shape.Path.class))
        .extracting(path -> path.getElements().isEmpty())
        .containsExactly(false, false, false);
  }

  @Test
  void theHighlightShowsARingOnHomeAndInTheModePanelWithoutMovingAnything(FxRobot robot)
      throws TimeoutException {
    List<Highlighted> home = new ArrayList<>();
    robot.type(KeyCode.UP, KeyCode.UP);
    home.add(highlighted(robot));
    robot.type(KeyCode.DOWN);
    home.add(highlighted(robot));
    robot.type(KeyCode.DOWN);
    home.add(highlighted(robot));
    robot.type(KeyCode.DOWN);
    home.add(highlighted(robot));
    robot.type(KeyCode.DOWN);
    home.add(highlighted(robot));

    assertThat(home)
        .extracting(Highlighted::node, Highlighted::ring)
        .containsExactly(
            tuple("new-session", true),
            tuple("resume", true),
            tuple("demo", true),
            tuple("settings-row", true),
            tuple("exit", true));

    openSessionSetup(robot);
    robot.press(KeyCode.CONTROL).type(KeyCode.A).release(KeyCode.CONTROL);
    Node modes = robot.lookup("#mode-panel").query();
    List<String> still = scenePlacements(robot, modes);
    List<Highlighted> panel = new ArrayList<>();
    List<List<String>> moved = new ArrayList<>();
    robot.type(KeyCode.RIGHT);
    for (int choice = 0; choice < 6; choice++) {
      panel.add(highlighted(robot));
      moved.add(scenePlacements(robot, modes));
      robot.type(KeyCode.DOWN);
    }

    assertThat(panel)
        .extracting(Highlighted::node, Highlighted::ring)
        .containsExactly(
            tuple("mode-header", true),
            tuple("shuffle-row", true),
            tuple("mode-header", true),
            tuple("quiz-count", true),
            tuple("hints-row", true),
            tuple("start", true));
    assertThat(moved).extracting(placements -> placements).containsOnly(still);
  }

  @Test
  void theEndRoundAccentFollowsTheHighlightWithoutMovingAnything(FxRobot robot)
      throws TimeoutException {
    openSessionSetup(robot);
    robot.press(KeyCode.CONTROL).type(KeyCode.A).release(KeyCode.CONTROL);
    robot.type(KeyCode.ENTER);
    robot.type(KeyCode.ESCAPE);
    Node dialog = robot.lookup("#round-confirmation").query();
    List<String> opened = scenePlacements(robot, dialog);
    List<List<String>> accented = new ArrayList<>();
    List<List<String>> moved = new ArrayList<>();
    accented.add(accented(robot));
    robot.type(KeyCode.LEFT);
    accented.add(accented(robot));
    moved.add(scenePlacements(robot, dialog));
    robot.type(KeyCode.RIGHT);
    accented.add(accented(robot));
    moved.add(scenePlacements(robot, dialog));

    assertThat(accented)
        .extracting(ids -> ids)
        .containsExactly(
            List.of("round-confirm-end"),
            List.of("round-confirm-cancel"),
            List.of("round-confirm-end"));
    assertThat(moved).extracting(placements -> placements).containsOnly(opened);
  }

  @Test
  void clickingPressToShowTheAnswerRevealsTheAnswer(FxRobot robot) throws TimeoutException {
    openSessionSetup(robot);
    robot.press(KeyCode.CONTROL).type(KeyCode.A).release(KeyCode.CONTROL);
    robot.type(KeyCode.ENTER);
    Node answer = robot.lookup("#round-answer").query();
    Node hint = robot.lookup("#round-answer-hint").query();
    boolean hiddenBefore = !answer.isVisible();

    robot.clickOn(hint);

    assertThat(List.of(hiddenBefore, answer.isVisible(), hint.isVisible()))
        .containsExactly(true, true, false);
  }

  @Test
  void oneFocusesTheChatFieldWhereDigitsTypeAndEscLeavesItBeforeEndingTheRound(FxRobot robot)
      throws TimeoutException {
    robot.type(KeyCode.DIGIT3);
    TreeView<TreeRowViewModel> tree = robot.lookup("#deck-tree").query();
    WaitForAsyncUtils.waitFor(5, TimeUnit.SECONDS, () -> tree.getExpandedItemCount() > 0);
    robot.press(KeyCode.CONTROL).type(KeyCode.A).release(KeyCode.CONTROL);
    robot.type(KeyCode.ENTER);
    robot.type(KeyCode.SPACE);
    robot.type(KeyCode.DIGIT1);
    TextField field = robot.lookup("#round-chat-field").queryAs(TextField.class);
    Node confirmation = robot.lookup("#round-confirmation").query();
    boolean focused = field.isFocused();
    robot.type(KeyCode.DIGIT2, KeyCode.SPACE, KeyCode.DIGIT3);
    String typed = field.getText();
    robot.type(KeyCode.ESCAPE);
    List<Boolean> leftTheField = List.of(field.isFocused(), confirmation.isVisible());
    robot.type(KeyCode.ESCAPE);

    assertThat(List.of(focused, confirmation.isVisible())).containsExactly(true, true);
    assertThat(typed).isEqualTo("2 3");
    assertThat(leftTheField).containsExactly(false, false);
  }

  private static List<String> accented(FxRobot robot) {
    return robot.lookup("#round-confirmation .button.accent").queryAll().stream()
        .map(Node::getId)
        .toList();
  }

  private static Highlighted highlighted(FxRobot robot) {
    PseudoClass highlighted = PseudoClass.getPseudoClass("highlighted");
    Node node =
        robot
            .lookup((Node candidate) ->
                candidate.isVisible() && candidate.getPseudoClassStates().contains(highlighted))
            .query();
    String name = node.getId() != null ? node.getId() : node.getStyleClass().getLast();
    return new Highlighted(name, drawsVisibleRingOutside(node));
  }

  private record Highlighted(String node, boolean ring) {}

  private static boolean drawsVisibleRingOutside(Node node) {
    BackgroundFill ring = ((Region) node).getBackground().getFills().getFirst();
    return ring.getInsets().getTop() < 0
        && ring.getFill() instanceof Color color
        && color.getOpacity() > 0;
  }

  private static List<String> scenePlacements(FxRobot robot, Node panel) {
    return robot.from(panel).lookup((Node node) -> node instanceof Region).queryAll().stream()
        .map(node -> node.getClass().getSimpleName() + node.localToScene(node.getLayoutBounds()))
        .toList();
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
