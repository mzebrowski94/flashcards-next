package dev.projectf.ui.shell;

import atlantafx.base.controls.ToggleSwitch;
import atlantafx.base.theme.Styles;
import dev.projectf.viewmodel.shell.SessionSetupViewModel;
import dev.projectf.viewmodel.shell.TreeRowViewModel;
import java.util.List;
import java.util.function.UnaryOperator;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableStringValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2OutlinedAL;
import org.kordamp.ikonli.material2.Material2OutlinedMZ;

public final class SessionSetupView {

  private static final double MODE_PANEL_WIDTH = 400;
  private static final double MODE_PANEL_MIN_WIDTH = 380;
  private static final double NUMBER_FIELD_WIDTH = 70;
  private static final String CHOSEN_CARD =
      "-fx-border-color: -color-accent-emphasis; -fx-background-color: -color-accent-subtle;"
          + " -app-surface: -color-accent-subtle;";
  private static final String CHOSEN_PILL =
      "-fx-background-color: -color-accent-emphasis; -fx-text-fill: white;";

  private final StackPane root = new StackPane();

  public SessionSetupView(SessionSetupViewModel viewModel) {
    TreeView<TreeRowViewModel> tree = tree(viewModel);
    TextField quizCount =
        numberField(
            "quiz-count",
            viewModel::quizCountAfterTyping,
            viewModel.quizCount(),
            viewModel.quizText(),
            viewModel.quizCountHighlighted());
    TextField hintWords =
        numberField(
            "hint-words",
            viewModel::hintWordsAfterTyping,
            viewModel.hintWords(),
            viewModel.hintWordsText(),
            viewModel.hintWordsHighlighted());
    hintWords.disableProperty().bind(viewModel.hintWordsDisabled());
    Node library = library(viewModel, tree);
    VBox.setVgrow(library, Priority.ALWAYS);
    HBox.setHgrow(library, Priority.ALWAYS);
    Node modes = modes(viewModel, quizCount, hintWords);
    HBox panels = new HBox(18, library, modes);
    root.getChildren().add(panels);
    PanelFocus.follow(
        root,
        viewModel.modePanel(),
        tree,
        modes,
        List.of(
            new PanelFocus.Field(viewModel.quizCountHighlighted(), quizCount),
            new PanelFocus.Field(viewModel.hintWordsHighlighted(), hintWords)));
    root.setPadding(new Insets(20, 22, 22, 22));
    root.getStyleClass().add("content");
  }

  public Parent root() {
    return root;
  }

  private static Node library(SessionSetupViewModel viewModel, TreeView<TreeRowViewModel> tree) {
    FontIcon folder = icon(Material2OutlinedAL.FOLDER_OPEN, "icon-22");
    Label caption = label(viewModel.libraryCaption(), "caption");
    Label path = label(viewModel.libraryPath(), "library-path");
    path.setId("library-path");
    VBox where = new VBox(2, caption, path);
    Button change = keyButton(viewModel.changeFolderText(), viewModel.changeFolderKey());
    change.setId("change-folder");
    change.setOnAction(event -> viewModel.changeFolder());
    Button rescan = iconKeyButton(Material2OutlinedMZ.REFRESH, viewModel.rescanKey());
    rescan.setId("rescan");
    tooltip(rescan, viewModel.rescanText());
    rescan.setOnAction(event -> viewModel.rescan());
    HBox libraryRow = new HBox(12, folder, where, spacer(), change, rescan);
    libraryRow.setAlignment(Pos.CENTER_LEFT);

    Button selectAll = keyButton(viewModel.selectAllText(), viewModel.selectAllKey());
    selectAll.getStyleClass().add(Styles.FLAT);
    selectAll.setOnAction(event -> viewModel.selectAll());
    Button deselectAll = keyButton(viewModel.deselectAllText(), viewModel.deselectAllKey());
    deselectAll.getStyleClass().add(Styles.FLAT);
    deselectAll.setOnAction(event -> viewModel.deselectAll());
    HBox header =
        new HBox(8, label(viewModel.treeTitle(), "panel-title"), spacer(), selectAll, deselectAll);
    header.setAlignment(Pos.CENTER_LEFT);

    VBox notice =
        new VBox(
            4,
            label(viewModel.unreadableTitle(), "notice-title"),
            label(viewModel.unreadableFiles(), "muted"));
    notice.getStyleClass().add("notice");
    visible(notice, viewModel.hasUnreadableFiles());

    VBox panel = new VBox(14, libraryRow, header, notice, body(viewModel, tree));
    panel.getStyleClass().add("panel");
    return panel;
  }

  private static TreeView<TreeRowViewModel> tree(SessionSetupViewModel viewModel) {
    TreeView<TreeRowViewModel> tree = new TreeView<>();
    tree.setId("deck-tree");
    tree.setShowRoot(false);
    tree.getStyleClass().add("deck-tree");
    tree.setCellFactory(view -> new TreeRowCell());
    tree.rootProperty().bind(viewModel.tree().map(SessionSetupView::treeRoot));
    tree.addEventFilter(
        KeyEvent.KEY_PRESSED,
        event -> {
          TreeItem<TreeRowViewModel> item = tree.getFocusModel().getFocusedItem();
          if (event.getCode() == KeyCode.SPACE && item != null) {
            item.getValue().toggle();
            event.consume();
          }
        });
    return tree;
  }

  private static Node body(SessionSetupViewModel viewModel, TreeView<TreeRowViewModel> tree) {
    visible(tree, Bindings.not(viewModel.empty()));

    Button change = keyButton(viewModel.changeFolderText(), viewModel.changeFolderKey());
    change.setOnAction(event -> viewModel.changeFolder());
    VBox empty = new VBox(14, label(viewModel.emptyText(), "hero-sub"), change);
    empty.setAlignment(Pos.CENTER);
    visible(empty, viewModel.empty());

    ProgressIndicator loading = new ProgressIndicator();
    loading.setMaxSize(48, 48);
    visible(loading, viewModel.loading());

    StackPane body = new StackPane(tree, empty, loading);
    VBox.setVgrow(body, Priority.ALWAYS);
    return body;
  }

  private static TreeItem<TreeRowViewModel> treeRoot(List<TreeRowViewModel> rows) {
    TreeItem<TreeRowViewModel> root = new TreeItem<>();
    rows.forEach(row -> root.getChildren().add(treeItem(row)));
    return root;
  }

  private static TreeItem<TreeRowViewModel> treeItem(TreeRowViewModel row) {
    TreeItem<TreeRowViewModel> item = new TreeItem<>(row);
    item.setExpanded(true);
    row.children().forEach(child -> item.getChildren().add(treeItem(child)));
    return item;
  }

  private static Node modes(
      SessionSetupViewModel viewModel, TextField quizCount, TextField hintWords) {
    HBox shuffleRow =
        optionRow(
            "shuffle-row",
            Material2OutlinedMZ.SHUFFLE,
            viewModel.shuffleText(),
            viewModel.shuffle(),
            viewModel.shuffleHighlighted());
    Node review =
        modeCard(
            Material2OutlinedMZ.STYLE,
            viewModel.reviewText(),
            viewModel.reviewDescription(),
            viewModel.reviewKey(),
            viewModel.reviewChosen(),
            viewModel.reviewHighlighted(),
            viewModel::chooseReview,
            shuffleRow);
    Node quiz =
        modeCard(
            Material2OutlinedAL.FACT_CHECK,
            viewModel.quizText(),
            viewModel.quizDescription(),
            viewModel.quizKey(),
            viewModel.quizChosen(),
            viewModel.quizHighlighted(),
            viewModel::chooseQuiz,
            quizCount(viewModel, quizCount));

    Label summary = label(viewModel.summary(), "summary");
    summary.setId("summary");
    Button start = startButton(viewModel);
    HighlightOutline.show(start, viewModel.startHighlighted());
    StackPane startHolder = new StackPane(start);
    tooltip(startHolder, viewModel.startReason());
    Label reason = label(viewModel.startReason(), "muted");
    visible(reason, viewModel.startDisabled());
    Region fill = new Region();
    VBox.setVgrow(fill, Priority.ALWAYS);
    VBox panel =
        new VBox(
            12,
            label(viewModel.modeTitle(), "panel-title"),
            review,
            quiz,
            options(viewModel, hintWords),
            fill,
            summary,
            startHolder,
            reason);
    panel.setId("mode-panel");
    panel.getStyleClass().add("panel");
    panel.setPrefWidth(MODE_PANEL_WIDTH);
    panel.setMinWidth(MODE_PANEL_MIN_WIDTH);
    return panel;
  }

  private static Node modeCard(
      Ikon ikon,
      ObservableStringValue title,
      ObservableStringValue description,
      String key,
      ObservableBooleanValue chosen,
      ObservableBooleanValue highlighted,
      Runnable choose,
      Node options) {
    StackPane tile = new StackPane(icon(ikon, "icon-24", "icon-accent"));
    tile.getStyleClass().add("icon-tile");
    Label descriptionLabel = label(description, "mode-description");
    descriptionLabel.setWrapText(true);
    VBox texts = new VBox(2, label(title, "mode-title"), descriptionLabel);
    HBox.setHgrow(texts, Priority.ALWAYS);
    KeyBadge badge = new KeyBadge(key);
    HBox heading = new HBox(14, tile, texts, badge);
    heading.setAlignment(Pos.TOP_LEFT);
    Button header = new Button(null, heading);
    header.getStyleClass().add("mode-header");
    header.setMaxWidth(Double.MAX_VALUE);
    header.accessibleTextProperty().bind(title);
    header.setOnAction(event -> choose.run());
    HighlightOutline.show(header, highlighted);
    VBox card = new VBox(10, header, options);
    card.getStyleClass().add("mode-card");
    card.styleProperty().bind(Bindings.when(chosen).then(CHOSEN_CARD).otherwise(""));
    card.setOnMouseClicked(event -> choose.run());
    return card;
  }

  private static Node quizCount(SessionSetupViewModel viewModel, TextField count) {
    HBox pills = new HBox();
    List<Integer> presets = viewModel.quizPresets();
    for (int preset : presets) {
      Button pill = new Button(String.valueOf(preset));
      pill.getStyleClass()
          .add(pills.getChildren().isEmpty() ? Styles.LEFT_PILL : Styles.CENTER_PILL);
      pill.styleProperty()
          .bind(Bindings.when(viewModel.quizCountChosen(preset)).then(CHOSEN_PILL).otherwise(""));
      pill.setOnAction(event -> viewModel.chooseQuizCount(preset));
      pills.getChildren().add(pill);
    }
    Button all = new Button();
    all.textProperty().bind(viewModel.allCardsText());
    all.getStyleClass().add(Styles.RIGHT_PILL);
    all.styleProperty()
        .bind(Bindings.when(viewModel.allCardsChosen()).then(CHOSEN_PILL).otherwise(""));
    all.setOnAction(event -> viewModel.chooseAllCards());
    pills.getChildren().add(all);

    HBox row = new HBox(10, pills, label(viewModel.orText(), "muted"), count);
    row.setAlignment(Pos.CENTER_LEFT);
    return row;
  }

  private static Node options(SessionSetupViewModel viewModel, TextField hintWords) {
    HBox hintsRow =
        optionRow(
            "hints-row",
            Material2OutlinedAL.LIGHTBULB,
            viewModel.hintsText(),
            viewModel.hints(),
            viewModel.hintsHighlighted());
    Label words = label(viewModel.hintWordsText(), "muted");
    words.disableProperty().bind(viewModel.hintWordsDisabled());
    hintsRow.getChildren().addAll(spacer(), hintWords, words);
    return new VBox(8, label(viewModel.optionsTitle(), "panel-title"), hintsRow);
  }

  private static HBox optionRow(
      String id,
      Ikon ikon,
      ObservableStringValue text,
      BooleanProperty on,
      ObservableBooleanValue highlighted) {
    ToggleSwitch toggle = new ToggleSwitch();
    toggle.selectedProperty().bindBidirectional(on);
    toggle.accessibleTextProperty().bind(text);
    HBox row = new HBox(8, icon(ikon, "icon-18"), label(text, "option-label"), toggle);
    row.setId(id);
    row.setAlignment(Pos.CENTER_LEFT);
    row.getStyleClass().add("option-row");
    HighlightOutline.show(row, highlighted);
    return row;
  }

  private static TextField numberField(
      String id,
      UnaryOperator<String> afterTyping,
      StringProperty value,
      ObservableStringValue accessibleText,
      ObservableBooleanValue highlighted) {
    TextField count = new TextField();
    count.setId(id);
    count.setPrefColumnCount(4);
    count.setMaxWidth(NUMBER_FIELD_WIDTH);
    count.setTextFormatter(
        new TextFormatter<String>(change -> {
          String shown = afterTyping.apply(change.getControlNewText());
          if (!shown.equals(change.getControlNewText())) {
            int caret =
                shown.equals(change.getControlText())
                    ? change.getControlCaretPosition()
                    : shown.length();
            change.setRange(0, change.getControlText().length());
            change.setText(shown);
            change.selectRange(caret, caret);
          }
          return change;
        }));
    count.textProperty().bindBidirectional(value);
    count.accessibleTextProperty().bind(accessibleText);
    HighlightOutline.show(count, highlighted);
    return count;
  }

  private static Button startButton(SessionSetupViewModel viewModel) {
    FontIcon play = icon(Material2OutlinedMZ.PLAY_ARROW, "icon-22", "icon-on-accent");
    Label text = label(viewModel.startText(), "start-label");
    KeyBadge badge = new KeyBadge(viewModel.startKey());
    badge.getStyleClass().add("on-accent");
    HBox graphic = new HBox(12, play, text, spacer(), badge);
    graphic.setAlignment(Pos.CENTER_LEFT);
    Button start = new Button(null, graphic);
    start.setId("start");
    start.getStyleClass().add("start");
    start.setMaxWidth(Double.MAX_VALUE);
    start.accessibleTextProperty().bind(viewModel.startText());
    start.disableProperty().bind(viewModel.startDisabled());
    start.setOnAction(event -> viewModel.start());
    return start;
  }

  private static Button keyButton(ObservableStringValue text, String key) {
    Label label = new Label();
    label.textProperty().bind(text);
    HBox graphic = new HBox(8, label, new KeyBadge(key));
    graphic.setAlignment(Pos.CENTER_LEFT);
    Button button = new Button(null, graphic);
    button.accessibleTextProperty().bind(text);
    return button;
  }

  private static Button iconKeyButton(Ikon ikon, String key) {
    HBox graphic = new HBox(8, icon(ikon, "icon-18"), new KeyBadge(key));
    graphic.setAlignment(Pos.CENTER_LEFT);
    return new Button(null, graphic);
  }

  private static void visible(Node node, ObservableBooleanValue shown) {
    node.visibleProperty().bind(shown);
    node.managedProperty().bind(node.visibleProperty());
  }

  private static void tooltip(Node node, ObservableStringValue text) {
    Tooltip tooltip = new Tooltip();
    tooltip.textProperty().bind(text);
    Tooltip.install(node, tooltip);
  }

  private static FontIcon icon(Ikon ikon, String... styleClasses) {
    FontIcon icon = new FontIcon(ikon);
    icon.getStyleClass().addAll(styleClasses);
    return icon;
  }

  private static Label label(ObservableStringValue text, String styleClass) {
    Label label = new Label();
    label.getStyleClass().add(styleClass);
    label.textProperty().bind(text);
    return label;
  }

  private static Region spacer() {
    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    return spacer;
  }
}
