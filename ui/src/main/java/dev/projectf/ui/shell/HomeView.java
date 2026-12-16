package dev.projectf.ui.shell;

import atlantafx.base.theme.Styles;
import dev.projectf.viewmodel.shell.HomeViewModel;
import javafx.beans.value.ObservableStringValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2OutlinedAL;
import org.kordamp.ikonli.material2.Material2OutlinedMZ;

public final class HomeView {

  private static final double COLUMN_WIDTH = 440;
  private static final double COLUMN_GAP = 56;
  private static final double ROW_CONTENT_WIDTH = 380;
  private static final double TOAST_WIDTH = 560;

  private final StackPane root = new StackPane();

  public HomeView(HomeViewModel viewModel) {
    HBox columns = new HBox(COLUMN_GAP, intro(viewModel), menu(viewModel));
    columns.setAlignment(Pos.CENTER);
    Node toast = modelConfigToast(viewModel);
    StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
    root.getChildren().addAll(columns, toast);
    root.setPadding(new Insets(22));
    root.getStyleClass().add("content");
  }

  public Parent root() {
    return root;
  }

  private static Node intro(HomeViewModel viewModel) {
    Label name = label(viewModel.appName(), "hero-name");
    Label description = label(viewModel.description(), "hero-sub");
    description.setWrapText(true);
    Label lastTitle = label(viewModel.lastSessionTitle(), "panel-title");
    Label last = label(viewModel.lastSessionText(), "muted");
    last.setId("last-session");
    last.setWrapText(true);
    VBox lastCard = new VBox(6, lastTitle, last);
    lastCard.getStyleClass().add("panel");
    Region gap = new Region();
    gap.setMinHeight(10);
    VBox intro = new VBox(16, name, description, gap, lastCard);
    intro.setAlignment(Pos.CENTER_LEFT);
    intro.setMaxWidth(COLUMN_WIDTH);
    return intro;
  }

  private static Node menu(HomeViewModel viewModel) {
    Button newSession =
        menuRow(
            Material2OutlinedAL.ADD_CIRCLE_OUTLINE,
            viewModel.newSessionText(),
            viewModel.newSessionKey());
    newSession.setId("new-session");
    newSession.setOnAction(event -> viewModel.newSession());
    HighlightOutline.show(newSession, viewModel.newSessionHighlighted());
    Button resume =
        menuRow(Material2OutlinedAL.HISTORY, viewModel.resumeText(), viewModel.resumeKey());
    resume.setId("resume");
    resume.disableProperty().bind(viewModel.resumeDisabled());
    resume.setOnAction(event -> viewModel.resume());
    HighlightOutline.show(resume, viewModel.resumeHighlighted());
    StackPane resumeHolder = new StackPane(resume);
    Tooltip reason = new Tooltip();
    reason.textProperty().bind(viewModel.resumeReason());
    Tooltip.install(resumeHolder, reason);
    Button demo = menuRow(Material2OutlinedMZ.SCIENCE, viewModel.demoText(), viewModel.demoKey());
    demo.setId("demo");
    demo.setOnAction(event -> viewModel.demo());
    HighlightOutline.show(demo, viewModel.demoHighlighted());
    Button settings =
        menuRow(Material2OutlinedMZ.SETTINGS, viewModel.settingsText(), viewModel.settingsKey());
    settings.setId("settings-row");
    settings.setOnAction(event -> viewModel.settings());
    HighlightOutline.show(settings, viewModel.settingsHighlighted());
    Button exit =
        menuRow(Material2OutlinedAL.EXIT_TO_APP, viewModel.exitText(), viewModel.exitKey());
    exit.setId("exit");
    exit.setOnAction(event -> viewModel.exit());
    HighlightOutline.show(exit, viewModel.exitHighlighted());
    VBox menu =
        new VBox(
            4,
            newSession,
            new Separator(),
            resumeHolder,
            new Separator(),
            demo,
            new Separator(),
            settings,
            new Separator(),
            exit);
    menu.getStyleClass().add("panel");
    menu.setPrefWidth(COLUMN_WIDTH);
    menu.setMaxWidth(COLUMN_WIDTH);
    menu.setMaxHeight(Region.USE_PREF_SIZE);
    return menu;
  }

  private static Node modelConfigToast(HomeViewModel viewModel) {
    FontIcon icon = new FontIcon(Material2OutlinedAL.ERROR_OUTLINE);
    icon.getStyleClass().addAll("icon-20", "icon-danger");
    Label text = label(viewModel.modelConfigWarningText(), "muted");
    text.setWrapText(true);
    Label problem = label(viewModel.modelConfigProblem(), "caption");
    problem.setId("model-config-problem");
    problem.setWrapText(true);
    VBox lines =
        new VBox(4, label(viewModel.modelConfigWarningTitle(), "notice-title"), text, problem);
    HBox.setHgrow(lines, Priority.ALWAYS);
    FontIcon close = new FontIcon(Material2OutlinedAL.CLOSE);
    close.getStyleClass().addAll("icon-18", "icon-muted");
    Button dismiss = new Button(null, close);
    dismiss.getStyleClass().addAll(Styles.FLAT, Styles.BUTTON_ICON);
    dismiss.accessibleTextProperty().bind(viewModel.dismissText());
    dismiss.setOnAction(event -> viewModel.dismissModelConfigWarning());
    Button settings = new Button();
    settings.setId("model-config-settings");
    settings.textProperty().bind(viewModel.settingsText());
    settings.getStyleClass().addAll(Styles.FLAT, Styles.ACCENT);
    settings.setOnAction(event -> viewModel.settings());
    HBox toast = new HBox(12, icon, lines, settings, dismiss);
    toast.setAlignment(Pos.CENTER_LEFT);
    toast.setId("model-config-toast");
    toast.getStyleClass().addAll("notice", "toast");
    toast.setMaxSize(TOAST_WIDTH, Region.USE_PREF_SIZE);
    toast.visibleProperty().bind(viewModel.modelConfigWarningShown());
    toast.managedProperty().bind(toast.visibleProperty());
    return toast;
  }

  private static Button menuRow(Ikon ikon, ObservableStringValue text, String key) {
    FontIcon icon = new FontIcon(ikon);
    icon.getStyleClass().addAll("icon-26", "icon-accent");
    Label label = label(text, "menu-label");
    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    HBox graphic = new HBox(16, icon, label, spacer, new KeyBadge(key));
    graphic.setAlignment(Pos.CENTER_LEFT);
    graphic.setPrefWidth(ROW_CONTENT_WIDTH);
    Button row = new Button(null, graphic);
    row.getStyleClass().add("menu-row");
    row.setMaxWidth(Double.MAX_VALUE);
    return row;
  }

  private static Label label(ObservableStringValue text, String styleClass) {
    Label label = new Label();
    label.getStyleClass().add(styleClass);
    label.textProperty().bind(text);
    return label;
  }
}
