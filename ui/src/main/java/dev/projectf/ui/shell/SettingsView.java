package dev.projectf.ui.shell;

import atlantafx.base.theme.Styles;
import dev.projectf.viewmodel.shell.ProviderRow;
import dev.projectf.viewmodel.shell.SettingsViewModel;
import java.util.List;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableStringValue;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.jspecify.annotations.Nullable;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2OutlinedAL;
import org.kordamp.ikonli.material2.Material2OutlinedMZ;

public final class SettingsView {

  private static final double COLUMN_WIDTH = 1100;
  private static final double LIST_WIDTH = 340;
  private static final double LIST_MIN_WIDTH = 300;
  private static final double TIMEOUT_WIDTH = 90;
  private static final double SPINNER_SIZE = 16;
  private static final PseudoClass CHOSEN = PseudoClass.getPseudoClass("chosen");
  private static final PseudoClass SAVED = PseudoClass.getPseudoClass("saved");

  private final VBox root = new VBox();

  public SettingsView(SettingsViewModel viewModel) {
    Label heading = label(viewModel.heading(), "settings-heading");
    Label intro = label(viewModel.intro(), "muted");
    HBox panels = new HBox(20, providerList(viewModel), details(viewModel));
    VBox column = new VBox(18, heading, intro, active(viewModel), banner(viewModel), panels);
    column.setMaxWidth(COLUMN_WIDTH);
    column.setPadding(new Insets(24, 22, 28, 22));
    StackPane centred = new StackPane(column);
    centred.setAlignment(Pos.TOP_CENTER);
    centred.getStyleClass().add("content");
    ScrollPane scroll = new ScrollPane(centred);
    scroll.setFitToWidth(true);
    scroll.getStyleClass().addAll("content", "round-scroll");
    VBox.setVgrow(scroll, Priority.ALWAYS);
    root.getChildren().addAll(scroll, footer(viewModel));
    root.getStyleClass().add("content");
  }

  public Parent root() {
    return root;
  }

  private static Node active(SettingsViewModel viewModel) {
    FontIcon on = icon(Material2OutlinedAL.CHECK_CIRCLE_OUTLINE, "icon-18", "icon-success");
    FontIcon off = icon(Material2OutlinedAL.CLOUD_OFF, "icon-18", "icon-muted");
    shown(on, Bindings.not(viewModel.activeOff()));
    shown(off, viewModel.activeOff());
    Label text = label(viewModel.activeText(), "settings-active");
    text.setId("settings-active");
    HBox line = new HBox(8, on, off, text);
    line.setAlignment(Pos.CENTER_LEFT);
    return line;
  }

  private static Node banner(SettingsViewModel viewModel) {
    Label problem = label(viewModel.bannerProblem(), "muted");
    problem.setWrapText(true);
    Label text = label(viewModel.bannerText(), "muted");
    text.setWrapText(true);
    VBox lines =
        new VBox(
            4,
            label(viewModel.bannerTitle(), "notice-title"),
            problem,
            text,
            label(viewModel.bannerPath(), "caption"));
    HBox banner =
        new HBox(12, icon(Material2OutlinedAL.ERROR_OUTLINE, "icon-20", "icon-danger"), lines);
    banner.setId("settings-banner");
    banner.getStyleClass().add("notice");
    shown(banner, viewModel.bannerShown());
    return banner;
  }

  private static Node providerList(SettingsViewModel viewModel) {
    VBox list = new VBox(4, label(viewModel.providersCaption(), "settings-caption"));
    for (ProviderRow row : viewModel.rows()) {
      list.getChildren().add(providerRow(row));
    }
    list.getStyleClass().add("panel");
    list.setPrefWidth(LIST_WIDTH);
    list.setMinWidth(LIST_MIN_WIDTH);
    list.setMaxHeight(Region.USE_PREF_SIZE);
    return list;
  }

  private static Node providerRow(ProviderRow row) {
    FontIcon icon = icon(providerIcon(row.key()), "icon-22", "icon-accent");
    StackPane tile = new StackPane(icon);
    tile.getStyleClass().add("ai-icon-tile");
    Label captions = new Label();
    captions.getStyleClass().add("caption");
    captions.textProperty().bind(row.captions().map(lines -> String.join("\n", lines)));
    shown(captions, Bindings.isNotEmpty(captions.textProperty()));
    VBox text = new VBox(2, label(row.name(), "settings-row-name"), captions);
    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    FontIcon tick = icon(Material2OutlinedAL.CHECK_CIRCLE_OUTLINE, "icon-22", "icon-success");
    shown(tick, row.inUse());
    HBox graphic = new HBox(12, tile, text, spacer, tick);
    graphic.setAlignment(Pos.CENTER_LEFT);
    Button button = new Button(null, graphic);
    button.setId("provider-" + row.key());
    button.getStyleClass().add("provider-row");
    button.setMaxWidth(Double.MAX_VALUE);
    graphic.prefWidthProperty().bind(button.widthProperty().subtract(24));
    PseudoState.bind(button, CHOSEN, row.chosen());
    button.setOnAction(event -> row.choose().run());
    return button;
  }

  private static Node details(SettingsViewModel viewModel) {
    FontIcon icon = icon(Material2OutlinedAL.BLOCK, "icon-26", "icon-accent");
    icon.iconCodeProperty().bind(viewModel.detailKey().map(SettingsView::providerIcon));
    StackPane tile = new StackPane(icon);
    tile.getStyleClass().add("icon-tile");
    VBox title =
        new VBox(
            2,
            label(viewModel.detailName(), "mode-title"),
            label(viewModel.detailDescription(), "muted"));
    HBox head = new HBox(12, tile, title);
    head.setAlignment(Pos.CENTER_LEFT);

    Label off = label(viewModel.offText(), "muted");
    off.setWrapText(true);
    shown(off, viewModel.offShown());

    TextField address = new TextField();
    address.setId("settings-address");
    address.textProperty().bindBidirectional(viewModel.addressProperty());
    address.promptTextProperty().bind(viewModel.addressPrompt());
    address.setOnAction(event -> viewModel.addressEntered());
    FieldLeft.on(address, viewModel::addressEntered);
    ComboBox<String> name = new ComboBox<>();
    name.setId("settings-name");
    name.setEditable(true);
    name.setMaxWidth(Double.MAX_VALUE);
    name.getEditor().textProperty().bindBidirectional(viewModel.nameProperty());
    name.promptTextProperty().bind(viewModel.namePrompt());
    ComboItems.show(name, viewModel.modelNames());
    HBox.setHgrow(name, Priority.ALWAYS);
    Button reload = new Button(null, icon(Material2OutlinedMZ.REFRESH, "icon-20"));
    reload.setId("settings-reload");
    reload.getStyleClass().addAll(Styles.BUTTON_ICON, Styles.FLAT);
    Tooltip reloadTip = new Tooltip();
    reloadTip.textProperty().bind(viewModel.reloadModelsText());
    reload.setTooltip(reloadTip);
    reload.setOnAction(event -> viewModel.reloadModels());
    HBox nameRow = new HBox(8, name, reload);
    nameRow.setAlignment(Pos.CENTER_LEFT);
    ProgressIndicator loading = spinner();
    shown(loading, viewModel.modelsLoading());
    FontIcon listFailed = icon(Material2OutlinedAL.ERROR_OUTLINE, "icon-18", "icon-warning");
    shown(listFailed, viewModel.modelsFailed());
    Label listCaption = label(viewModel.modelsCaption(), "caption");
    listCaption.setWrapText(true);
    HBox nameCaption = new HBox(6, loading, listFailed, listCaption);
    nameCaption.setAlignment(Pos.CENTER_LEFT);
    shown(nameCaption, Bindings.isNotEmpty(viewModel.modelsCaption()));
    TextField timeout = new TextField();
    timeout.setId("settings-timeout");
    timeout.setPrefWidth(TIMEOUT_WIDTH);
    timeout.setMaxWidth(TIMEOUT_WIDTH);
    timeout.textProperty().bindBidirectional(viewModel.timeoutProperty());
    HBox timeoutRow = new HBox(8, timeout, label(viewModel.timeoutUnit(), "muted"));
    timeoutRow.setAlignment(Pos.CENTER_LEFT);
    VBox fields =
        new VBox(
            16,
            field(
                viewModel.addressLabel(),
                address,
                viewModel.addressCaption(),
                viewModel.addressRefusal(),
                address),
            field(
                viewModel.nameLabel(),
                new VBox(6, nameRow, nameCaption),
                null,
                viewModel.nameRefusal(),
                name),
            field(
                viewModel.timeoutLabel(),
                timeoutRow,
                viewModel.timeoutCaption(),
                viewModel.timeoutRefusal(),
                timeout),
            keyField(viewModel),
            cloudLine(viewModel));
    shown(fields, Bindings.not(viewModel.offShown()));

    VBox details = new VBox(16, head, off, fields);
    details.getStyleClass().add("panel");
    details.setMaxHeight(Region.USE_PREF_SIZE);
    HBox.setHgrow(details, Priority.ALWAYS);
    return details;
  }

  private static Node keyField(SettingsViewModel viewModel) {
    Label storedText = label(viewModel.storedKeyText(), "settings-stored-key");
    Button replace = flatButton(viewModel.replaceKeyText(), Material2OutlinedAL.EDIT);
    replace.setOnAction(event -> viewModel.replaceKey());
    Button delete = flatButton(viewModel.deleteKeyText(), Material2OutlinedAL.DELETE_OUTLINE);
    delete.getStyleClass().add(Styles.DANGER);
    delete.setOnAction(event -> viewModel.deleteKey());
    Region storedSpacer = new Region();
    HBox.setHgrow(storedSpacer, Priority.ALWAYS);
    HBox storedRow =
        new HBox(
            8,
            icon(Material2OutlinedAL.LOCK, "icon-20", "icon-success"),
            storedText,
            storedSpacer,
            replace,
            delete);
    storedRow.setId("settings-stored-key");
    storedRow.setAlignment(Pos.CENTER_LEFT);
    storedRow.getStyleClass().add("settings-stored-key-row");
    shown(storedRow, viewModel.storedKeyShown());

    PasswordField key = new PasswordField();
    key.setId("settings-key");
    key.textProperty().bindBidirectional(viewModel.keyProperty());
    key.promptTextProperty().bind(viewModel.keyPrompt());
    key.setDisable(!viewModel.keyFieldEnabled());
    FieldLeft.on(key, viewModel::keyLeft);
    HBox.setHgrow(key, Priority.ALWAYS);
    Button keep = new Button();
    keep.textProperty().bind(viewModel.keepStoredKeyText());
    keep.getStyleClass().add(Styles.FLAT);
    keep.setOnAction(event -> viewModel.keepStoredKey());
    shown(keep, viewModel.keepStoredKeyShown());
    HBox fieldRow = new HBox(8, key, keep);
    fieldRow.setAlignment(Pos.CENTER_LEFT);
    shown(fieldRow, viewModel.keyFieldShown());

    Node field =
        field(
            viewModel.keyLabel(),
            new VBox(storedRow, fieldRow),
            viewModel.keyCaption(),
            viewModel.keyRefusal(),
            key);
    shown(field, viewModel.keyShown());
    return field;
  }

  private static Node cloudLine(SettingsViewModel viewModel) {
    Label text = label(viewModel.cloudText(), "muted");
    text.setWrapText(true);
    HBox line = new HBox(8, icon(Material2OutlinedMZ.PUBLIC, "icon-18", "icon-muted"), text);
    line.setId("settings-cloud");
    line.setAlignment(Pos.CENTER_LEFT);
    shown(line, viewModel.cloudShown());
    return line;
  }

  private static Button flatButton(ObservableStringValue text, Ikon ikon) {
    Button button = new Button(null, icon(ikon, "icon-18"));
    button.textProperty().bind(text);
    button.getStyleClass().add(Styles.FLAT);
    return button;
  }

  private static Node field(
      ObservableStringValue labelText,
      Node control,
      @Nullable ObservableStringValue captionText,
      ObservableStringValue refusalText,
      Node marked) {
    VBox field = new VBox(6, label(labelText, "settings-label"), control);
    if (captionText != null) {
      Label caption = label(captionText, "caption");
      caption.setWrapText(true);
      field.getChildren().add(caption);
    }
    Label refusal = label(refusalText, "settings-refusal");
    ObservableBooleanValue refused = Bindings.isNotEmpty(refusalText);
    shown(refusal, refused);
    PseudoState.bind(marked, Styles.STATE_DANGER, refused);
    field.getChildren().add(refusal);
    return field;
  }

  private static Node footer(SettingsViewModel viewModel) {
    Label result = label(viewModel.resultText(), "settings-result-text");
    result.setWrapText(true);
    HBox resultBox = new HBox(result);
    resultBox.setId("settings-result");
    resultBox.getStyleClass().add("settings-result");
    PseudoState.bind(resultBox, SAVED, viewModel.resultSaved());
    shown(resultBox, viewModel.resultShown());

    Label saveLabel = label(viewModel.saveText(), "settings-save-label");
    HBox saveGraphic = new HBox(10, saveLabel, new KeyBadge(viewModel.saveKey()));
    saveGraphic.setAlignment(Pos.CENTER);
    Button save = new Button(null, saveGraphic);
    save.setId("settings-save");
    save.getStyleClass().addAll(Styles.ACCENT, "settings-save");
    save.setOnAction(event -> viewModel.save());
    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    HBox testGraphic =
        new HBox(
            10,
            icon(Material2OutlinedMZ.NETWORK_CHECK, "icon-20"),
            label(viewModel.testText(), "settings-test-label"),
            new KeyBadge(viewModel.testKey()));
    testGraphic.setAlignment(Pos.CENTER);
    Button test = new Button(null, testGraphic);
    test.setId("settings-test");
    test.disableProperty().bind(viewModel.testDisabled());
    test.setOnAction(event -> viewModel.testConnection());
    HBox actions = new HBox(test, spacer, save);
    actions.setAlignment(Pos.CENTER_RIGHT);
    shown(actions, Bindings.not(viewModel.leaveQuestionShown()));

    Button keep = new Button();
    keep.textProperty().bind(viewModel.keepEditingText());
    keep.setOnAction(event -> viewModel.keepEditing());
    Button discard = new Button();
    discard.textProperty().bind(viewModel.discardText());
    discard.getStyleClass().add(Styles.DANGER);
    discard.setOnAction(event -> viewModel.discard());
    Region questionSpacer = new Region();
    HBox.setHgrow(questionSpacer, Priority.ALWAYS);
    HBox question =
        new HBox(
            10,
            icon(Material2OutlinedAL.HELP_OUTLINE, "icon-20", "icon-muted"),
            label(viewModel.leaveQuestion(), "settings-question"),
            questionSpacer,
            keep,
            discard);
    question.setId("settings-leave");
    question.setAlignment(Pos.CENTER_LEFT);
    shown(question, viewModel.leaveQuestionShown());

    ProgressIndicator testing = spinner();
    shown(testing, viewModel.testRunning());
    FontIcon passed = icon(Material2OutlinedAL.CHECK_CIRCLE_OUTLINE, "icon-18", "icon-success");
    shown(passed, viewModel.testPassed());
    FontIcon failed = icon(Material2OutlinedAL.ERROR_OUTLINE, "icon-18", "icon-danger");
    shown(failed, Bindings.not(Bindings.or(viewModel.testRunning(), viewModel.testPassed())));
    Label testText = label(viewModel.testResult(), "settings-test-text");
    testText.setWrapText(true);
    HBox testLine = new HBox(8, testing, passed, failed, testText);
    testLine.setId("settings-test-result");
    testLine.setAlignment(Pos.CENTER_LEFT);
    shown(testLine, viewModel.testShown());

    VBox footer = new VBox(12, testLine, resultBox, actions, question);
    footer.getStyleClass().add("settings-footer");
    return footer;
  }

  private static ProgressIndicator spinner() {
    ProgressIndicator spinner = new ProgressIndicator();
    spinner.setPrefSize(SPINNER_SIZE, SPINNER_SIZE);
    spinner.setMaxSize(SPINNER_SIZE, SPINNER_SIZE);
    return spinner;
  }

  private static Ikon providerIcon(String key) {
    return switch (key) {
      case "ollama" -> Material2OutlinedAL.COMPUTER;
      case "anthropic" -> Material2OutlinedAL.CLOUD;
      case "openai_compatible" -> Material2OutlinedAL.DNS;
      case "mock" -> Material2OutlinedMZ.SCIENCE;
      default -> Material2OutlinedAL.BLOCK;
    };
  }

  private static void shown(Node node, ObservableBooleanValue visible) {
    node.visibleProperty().bind(visible);
    node.managedProperty().bind(node.visibleProperty());
  }

  private static FontIcon icon(Ikon ikon, String... styleClasses) {
    FontIcon icon = new FontIcon(ikon);
    icon.getStyleClass().addAll(List.of(styleClasses));
    return icon;
  }

  private static Label label(ObservableStringValue text, String styleClass) {
    Label label = new Label();
    label.getStyleClass().add(styleClass);
    label.textProperty().bind(text);
    return label;
  }
}
