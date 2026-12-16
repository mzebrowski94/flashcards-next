package dev.projectf.ui.shell;

import atlantafx.base.theme.Styles;
import dev.projectf.viewmodel.shell.AiAction;
import dev.projectf.viewmodel.shell.AiPanelViewModel;
import java.util.Locale;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableStringValue;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2OutlinedAL;
import org.kordamp.ikonli.material2.Material2OutlinedMZ;

final class AiPanelView {

  private final StackPane root;

  AiPanelView(AiPanelViewModel viewModel) {
    FontIcon gear = icon(Material2OutlinedMZ.SETTINGS, "icon-20", "icon-accent");
    VBox box =
        new VBox(
            10,
            header(viewModel, gear),
            message(viewModel),
            error(viewModel),
            voiceAnswerToast(viewModel),
            actions(viewModel));
    box.getStyleClass().add("ai-panel");
    box.setId("ai-panel");
    AiSweep sweep = new AiSweep(box, gear, viewModel.loading());
    root = new StackPane(box, sweep.border());
    root.getChildren().addAll(sweep.probes());
  }

  Node root() {
    return root;
  }

  private static Node header(AiPanelViewModel viewModel, FontIcon gear) {
    FontIcon cloudOff = icon(Material2OutlinedAL.CLOUD_OFF, "icon-20", "icon-muted");
    shown(cloudOff, Bindings.not(viewModel.connected()));
    Label title = label(viewModel.title(), "ai-title");
    Label status = label(viewModel.status(), "ai-status");
    status.setId("ai-status");
    shown(gear, viewModel.loading());
    FontIcon chevron = new FontIcon();
    chevron.getStyleClass().addAll("icon-22", "icon-muted");
    ObservableBooleanValue expanded = viewModel.expanded();
    chevron
        .iconCodeProperty()
        .bind(
            Bindings.createObjectBinding(
                () ->
                    expanded.get()
                        ? Material2OutlinedAL.EXPAND_MORE
                        : Material2OutlinedAL.EXPAND_LESS,
                expanded));
    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    HBox header =
        new HBox(
            10,
            cloudOff,
            title,
            status,
            spacer,
            gear,
            cancel(viewModel),
            chevron,
            new KeyBadge(viewModel.toggleKey()));
    header.setId("ai-header");
    header.setAlignment(Pos.CENTER_LEFT);
    header.setMinHeight(32);
    header.setCursor(Cursor.HAND);
    header.setOnMouseClicked(event -> viewModel.toggle());
    return header;
  }

  private static Node cancel(AiPanelViewModel viewModel) {
    HBox graphic =
        new HBox(
            6,
            icon(Material2OutlinedAL.CLOSE, "icon-20", "icon-muted"),
            new KeyBadge(viewModel.cancelKey()));
    graphic.setAlignment(Pos.CENTER_LEFT);
    Button cancel = new Button(null, graphic);
    cancel.getStyleClass().add(Styles.FLAT);
    cancel.setId("ai-cancel");
    cancel.setFocusTraversable(false);
    cancel.accessibleTextProperty().bind(viewModel.cancelText());
    Tooltip tip = new Tooltip();
    tip.textProperty().bind(viewModel.cancelText());
    cancel.setTooltip(tip);
    cancel.setOnAction(event -> viewModel.cancel());
    cancel.addEventHandler(
        MouseEvent.MOUSE_PRESSED,
        event -> {
          viewModel.cancel();
          event.consume();
        });
    cancel.addEventHandler(MouseEvent.MOUSE_RELEASED, MouseEvent::consume);
    cancel.addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);
    shown(cancel, viewModel.cancelShown());
    return cancel;
  }

  private static Node message(AiPanelViewModel viewModel) {
    Label title = label(viewModel.disconnectedTitle(), "ai-message-title");
    Label text = label(viewModel.disconnectedText(), "ai-message-text");
    text.setWrapText(true);
    VBox lines = new VBox(2, title, text);
    HBox.setHgrow(lines, Priority.ALWAYS);
    Button settings = new Button();
    settings.setId("ai-open-settings");
    settings.textProperty().bind(viewModel.openSettingsText());
    settings.getStyleClass().addAll(Styles.FLAT, Styles.ACCENT);
    settings.setOnAction(event -> viewModel.openSettings());
    HBox message =
        new HBox(12, icon(Material2OutlinedAL.CLOUD_OFF, "icon-24", "icon-muted"), lines, settings);
    message.setAlignment(Pos.CENTER_LEFT);
    message.getStyleClass().add("ai-message");
    message.setId("ai-message");
    shown(message, viewModel.disconnectedMessageShown());
    return message;
  }

  private static Node error(AiPanelViewModel viewModel) {
    Label text = label(viewModel.errorText(), "ai-error-text");
    text.setWrapText(true);
    Label cause = label(viewModel.errorCause(), "ai-error-cause");
    cause.setWrapText(true);
    Tooltip detail = new Tooltip();
    detail.textProperty().bind(viewModel.errorDetail());
    cause
        .tooltipProperty()
        .bind(
            Bindings.when(Bindings.isEmpty(viewModel.errorDetail()))
                .then((Tooltip) null)
                .otherwise(detail));
    VBox lines = new VBox(2, text, cause);
    Button retry = new Button(null, icon(Material2OutlinedMZ.REFRESH, "icon-18", "icon-danger"));
    retry.textProperty().bind(viewModel.retryText());
    retry.getStyleClass().addAll(Styles.FLAT, "ai-retry");
    retry.setId("ai-retry");
    retry.setOnAction(event -> viewModel.retry());
    Button dismiss = new Button(null, icon(Material2OutlinedAL.CLOSE, "icon-18", "icon-muted"));
    dismiss.getStyleClass().addAll(Styles.FLAT, Styles.BUTTON_ICON);
    dismiss.accessibleTextProperty().bind(viewModel.dismissText());
    dismiss.setOnAction(event -> viewModel.dismissError());
    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    HBox error =
        new HBox(
            10,
            icon(Material2OutlinedAL.ERROR_OUTLINE, "icon-20", "icon-danger"),
            lines,
            spacer,
            retry,
            dismiss);
    error.setAlignment(Pos.CENTER_LEFT);
    error.getStyleClass().add("ai-error");
    error.setId("ai-error");
    shown(error, Bindings.and(viewModel.errorShown(), viewModel.expanded()));
    return error;
  }

  private static Node voiceAnswerToast(AiPanelViewModel viewModel) {
    Label text = label(viewModel.voiceAnswerToastText(), "muted");
    text.setWrapText(true);
    HBox.setHgrow(text, Priority.ALWAYS);
    text.setMaxWidth(Double.MAX_VALUE);
    Button dismiss = new Button(null, icon(Material2OutlinedAL.CLOSE, "icon-18", "icon-muted"));
    dismiss.getStyleClass().addAll(Styles.FLAT, Styles.BUTTON_ICON);
    dismiss.accessibleTextProperty().bind(viewModel.dismissText());
    dismiss.setOnAction(event -> viewModel.dismissVoiceAnswerToast());
    HBox toast =
        new HBox(10, icon(Material2OutlinedMZ.MIC_OFF, "icon-20", "icon-muted"), text, dismiss);
    toast.setAlignment(Pos.CENTER_LEFT);
    toast.getStyleClass().addAll("notice", "toast");
    toast.setId("ai-voice-answer-toast");
    shown(toast, Bindings.and(viewModel.voiceAnswerToastShown(), viewModel.expanded()));
    return toast;
  }

  private static Node actions(AiPanelViewModel viewModel) {
    HBox row =
        new HBox(
            10,
            action(viewModel, AiAction.ASK, Material2OutlinedAL.FORUM),
            action(viewModel, AiAction.TRANSLATE, Material2OutlinedMZ.TRANSLATE),
            action(viewModel, AiAction.MNEMONIC, Material2OutlinedAL.LIGHTBULB),
            action(viewModel, AiAction.CONDENSE, Material2OutlinedMZ.SHORT_TEXT),
            voiceAnswer(viewModel));
    shown(row, viewModel.expanded());
    return row;
  }

  private static Node voiceAnswer(AiPanelViewModel viewModel) {
    Button button = action(viewModel, AiAction.VOICE_ANSWER, Material2OutlinedMZ.RECORD_VOICE_OVER);
    AiSweep sweep = new AiSweep(button, null, viewModel.recording());
    sweep.border().getStyleClass().add("ai-action-sweep");
    StackPane voice = new StackPane(button, sweep.border());
    voice.getChildren().addAll(sweep.probes());
    voice.setMaxWidth(Double.MAX_VALUE);
    HBox.setHgrow(voice, Priority.ALWAYS);
    Ticker.whileOn(voice, viewModel.recording(), viewModel::tick);
    return voice;
  }

  private static Button action(AiPanelViewModel viewModel, AiAction action, Ikon ikon) {
    StackPane tile = new StackPane(icon(ikon, "icon-22", "icon-accent"));
    tile.getStyleClass().add("ai-icon-tile");
    Label name = label(viewModel.actionText(action), "ai-action-label");
    Label status = label(viewModel.actionStatus(action), "ai-action-status");
    shown(status, Bindings.isNotEmpty(viewModel.actionStatus(action)));
    VBox text = new VBox(0, name, status);
    text.setAlignment(Pos.CENTER_LEFT);
    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    HBox graphic = new HBox(10, tile, text, spacer);
    if (action == AiAction.TRANSLATE) {
      graphic.getChildren().add(flagChip(viewModel));
    }
    graphic.getChildren().add(new KeyBadge(action.key()));
    graphic.setAlignment(Pos.CENTER_LEFT);
    Button button = new Button(null, graphic);
    button.getStyleClass().add("ai-action");
    button.setId("ai-" + action.name().toLowerCase(Locale.ROOT));
    button.setMaxWidth(Double.MAX_VALUE);
    button.setFocusTraversable(false);
    HBox.setHgrow(button, Priority.ALWAYS);
    button.disableProperty().bind(viewModel.disabled(action));
    button.accessibleTextProperty().bind(viewModel.actionText(action));
    button.setOnAction(event -> viewModel.run(action));
    return button;
  }

  private static Node flagChip(AiPanelViewModel viewModel) {
    StackPane chip = Flags.polishOrEnglish(viewModel.translationIntoPolish());
    chip.getStyleClass().add("ai-flag-chip");
    chip.setId("ai-flag-chip");
    chip.setCursor(Cursor.HAND);
    Tooltip tip = new Tooltip();
    tip.textProperty().bind(viewModel.switchTargetText());
    Tooltip.install(chip, tip);
    chip.addEventHandler(
        MouseEvent.MOUSE_PRESSED,
        event -> {
          viewModel.switchTranslationTarget();
          event.consume();
        });
    chip.addEventHandler(MouseEvent.MOUSE_RELEASED, MouseEvent::consume);
    chip.addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);
    return chip;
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

  private static void shown(Node node, ObservableBooleanValue shown) {
    node.visibleProperty().bind(shown);
    node.managedProperty().bind(node.visibleProperty());
  }
}
