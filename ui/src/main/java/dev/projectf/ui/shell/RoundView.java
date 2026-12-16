package dev.projectf.ui.shell;

import atlantafx.base.theme.Styles;
import dev.projectf.viewmodel.shell.AiAction;
import dev.projectf.viewmodel.shell.AiPanelViewModel;
import dev.projectf.viewmodel.shell.AnswerTab;
import dev.projectf.viewmodel.shell.EvaluationRow;
import dev.projectf.viewmodel.shell.FollowUpRow;
import dev.projectf.viewmodel.shell.RoundViewModel;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableDoubleValue;
import javafx.beans.value.ObservableIntegerValue;
import javafx.beans.value.ObservableObjectValue;
import javafx.beans.value.ObservableStringValue;
import javafx.event.Event;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2OutlinedAL;
import org.kordamp.ikonli.material2.Material2OutlinedMZ;

public final class RoundView {

  private static final double COLUMN_MAX_WIDTH = 1250;
  private static final double QUESTION_SIZE = 24;
  private static final double BUBBLE_MAX_WIDTH = 560;
  private static final double BUBBLE_TEXT_SCALE = 15.0 / 17;
  private static final double CHAT_HEIGHT_SHARE = 0.35;

  private final StackPane root = new StackPane();

  public RoundView(RoundViewModel viewModel) {
    TextSelection selection = new TextSelection();
    VBox column =
        new VBox(
            16,
            meta(viewModel),
            progress(viewModel),
            questionCard(viewModel, selection),
            answer(viewModel, selection, root),
            new AiPanelView(viewModel.ai()).root(),
            controls(viewModel));
    column.setMaxWidth(COLUMN_MAX_WIDTH);
    column.setPadding(new Insets(20, 22, 22, 22));
    root.getChildren().addAll(column, confirmation(viewModel));
    root.getStyleClass().add("content");
    selection.copyWithShortcut(root);
  }

  public Parent root() {
    return root;
  }

  private static Node meta(RoundViewModel viewModel) {
    Label position = label(viewModel.position(), "round-position");
    position.setId("round-position");
    Label breadcrumb = label(viewModel.breadcrumb(), "count-pill");
    breadcrumb.setId("round-breadcrumb");
    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    HBox meta = new HBox(12, position, spacer, breadcrumb);
    meta.setAlignment(Pos.CENTER_LEFT);
    return meta;
  }

  private static Node progress(RoundViewModel viewModel) {
    ProgressBar bar = new ProgressBar();
    bar.progressProperty().bind(viewModel.progress());
    bar.setMaxWidth(Double.MAX_VALUE);
    bar.getStyleClass().addAll(Styles.SMALL, "round-progress");
    return bar;
  }

  private static Node questionCard(RoundViewModel viewModel, TextSelection selection) {
    ObservableStringValue text = viewModel.question();
    ObservableDoubleValue scale = viewModel.zoomScale();
    BorderPane card = new BorderPane();
    card.getStyleClass().add("panel");
    card.centerProperty()
        .bind(
            Bindings.createObjectBinding(
                () -> {
                  selection.clear();
                  return question(text.get(), scale.get(), selection);
                },
                text,
                scale));
    return card;
  }

  private static Node question(String text, double scale, TextSelection selection) {
    Text question = new Text(text);
    question.setId("round-question");
    question.getStyleClass().add("round-question");
    question.setStyle(String.format(Locale.ROOT, "-fx-font-size: %.1fpx;", QUESTION_SIZE * scale));
    SelectableFlow flow = new SelectableFlow(new TextFlow(question));
    selection.attach(flow, PlainText.of(text), List.of(flow));
    return flow;
  }

  private static Node answer(RoundViewModel viewModel, TextSelection selection, Region round) {
    ObservableStringValue markdown = viewModel.answer();
    ObservableDoubleValue scale = viewModel.zoomScale();
    ObservableBooleanValue hintShown = viewModel.hintShown();
    ObservableIntegerValue hintWords = viewModel.hintWords();
    AiPanelViewModel ai = viewModel.ai();
    ObservableObjectValue<AnswerTab> tab = ai.selectedTab();
    ObservableStringValue reply = ai.tabReply();
    BorderPane answer = new BorderPane();
    answer.setId("round-answer");
    answer
        .centerProperty()
        .bind(
            Bindings.createObjectBinding(
                () -> {
                  selection.clear();
                  if (tab.get() != AnswerTab.ANSWER) {
                    return new AnswerText(reply.get(), scale.get(), AnswerText.WHOLE, selection);
                  }
                  return new AnswerText(
                      markdown.get(),
                      scale.get(),
                      hintShown.get() ? hintWords.get() : AnswerText.WHOLE,
                      selection);
                },
                markdown,
                scale,
                hintShown,
                hintWords,
                tab,
                reply));
    visible(answer, viewModel.revealed());
    zoom(answer, viewModel);
    HBox hint =
        new HBox(
            10, new KeyBadge(viewModel.nextKey()), label(viewModel.answerHint(), "answer-hint"));
    hint.setId("round-answer-hint");
    hint.setAlignment(Pos.CENTER);
    hint.setPadding(new Insets(30));
    hint.setCursor(Cursor.HAND);
    hint.setOnMouseClicked(event -> viewModel.next());
    hint.visibleProperty().bind(answer.visibleProperty().not());
    hint.managedProperty().bind(hint.visibleProperty());
    StackPane body = new StackPane(answer, hint);
    body.setAlignment(Pos.TOP_LEFT);
    HBox.setHgrow(body, Priority.ALWAYS);
    Region edge = new Region();
    edge.getStyleClass().add("answer-edge");
    HBox card = new HBox(14, edge, body);
    card.getStyleClass().add("answer-card");
    Node evaluation = evaluation(ai, scale, selection);
    Node mnemonic = mnemonic(ai, scale, selection);
    Node chat = chat(ai, scale, selection, round);
    VBox parts = new VBox(12, card, evaluation, mnemonic, chat);
    ScrollPane scroll = new ScrollPane(parts);
    scroll.setFitToWidth(true);
    Glide.to(evaluation, scroll, ai.landings(AiAction.VOICE_ANSWER));
    Glide.to(mnemonic, scroll, ai.landings(AiAction.MNEMONIC));
    Glide.to(chat, scroll, ai.landings(AiAction.ASK));
    ObservableIntegerValue condensed = ai.landings(AiAction.CONDENSE);
    ObservableIntegerValue translated = ai.landings(AiAction.TRANSLATE);
    Glide.to(
        card,
        scroll,
        Bindings.createIntegerBinding(
            () -> condensed.get() + translated.get(), condensed, translated));
    scroll.getStyleClass().add("round-scroll");
    VBox.setVgrow(scroll, Priority.ALWAYS);
    VBox area = new VBox(4, tabBar(ai), scroll);
    VBox.setVgrow(area, Priority.ALWAYS);
    return area;
  }

  private static Node tabBar(AiPanelViewModel ai) {
    ObservableObjectValue<List<AnswerTab>> tabs = ai.tabs();
    ObservableObjectValue<AnswerTab> selected = ai.selectedTab();
    HBox bar = new HBox();
    bar.getStyleClass().add("answer-tab-bar");
    for (AnswerTab tab : AnswerTab.values()) {
      Button button = new Button();
      button.textProperty().bind(ai.tabText(tab));
      button.getStyleClass().add("answer-tab");
      button.setFocusTraversable(false);
      button.setOnAction(event -> ai.select(tab));
      if (tab == AnswerTab.TRANSLATION) {
        StackPane flag = Flags.polishOrEnglish(ai.translationIntoPolish());
        flag.setOpacity(0.8);
        button.setGraphic(flag);
        button.setContentDisplay(ContentDisplay.RIGHT);
      }
      visible(button, Bindings.createBooleanBinding(() -> tabs.get().contains(tab), tabs));
      HighlightOutline.show(
          button, Bindings.createBooleanBinding(() -> selected.get() == tab, selected));
      bar.getChildren().add(button);
    }
    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    KeyBadge key = new KeyBadge(ai.nextTabKey());
    bar.getChildren().addAll(spacer, key);
    bar.setAlignment(Pos.CENTER_LEFT);
    visible(bar, Bindings.createBooleanBinding(() -> !tabs.get().isEmpty(), tabs));
    return bar;
  }

  private static Node evaluation(
      AiPanelViewModel ai, ObservableDoubleValue scale, TextSelection selection) {
    ObservableObjectValue<EvaluationRow> row = ai.evaluation();
    Label verdict = label(part(row, EvaluationRow::verdict), "evaluation-verdict");
    Label score = label(part(row, EvaluationRow::score), "evaluation-score");
    ObservableStringValue tone =
        Bindings.createStringBinding(
            () -> "-fx-text-fill: -color-" + row.get().tone() + "-fg;", row);
    verdict.styleProperty().bind(tone);
    score.styleProperty().bind(tone);
    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    HBox head =
        new HBox(10, label(ai.evaluationTitle(), "mnemonic-caption"), spacer, verdict, score);
    head.setAlignment(Pos.BASELINE_LEFT);
    TitledPane transcript =
        new TitledPane(null, markdown(part(row, EvaluationRow::transcript), scale, selection));
    transcript.textProperty().bind(ai.transcriptCaption());
    transcript.setExpanded(false);
    transcript.setFocusTraversable(false);
    transcript.getStyleClass().add("evaluation-transcript");
    VBox card =
        new VBox(
            8, head, markdown(part(row, EvaluationRow::feedback), scale, selection), transcript);
    card.getStyleClass().add("evaluation-card");
    card.setId("round-evaluation");
    visible(card, ai.evaluationShown());
    return card;
  }

  private static ObservableStringValue part(
      ObservableObjectValue<EvaluationRow> row, Function<EvaluationRow, String> field) {
    return Bindings.createStringBinding(() -> field.apply(row.get()), row);
  }

  private static Node markdown(
      ObservableStringValue markdown, ObservableDoubleValue scale, TextSelection selection) {
    BorderPane text = new BorderPane();
    text.centerProperty()
        .bind(
            Bindings.createObjectBinding(
                () -> new AnswerText(markdown.get(), scale.get(), AnswerText.WHOLE, selection),
                markdown,
                scale));
    return text;
  }

  private static Node mnemonic(
      AiPanelViewModel ai, ObservableDoubleValue scale, TextSelection selection) {
    Node text = markdown(ai.mnemonic(), scale, selection);
    Label caption = label(ai.mnemonicCaption(), "mnemonic-caption");
    VBox body = new VBox(4, caption, text);
    HBox.setHgrow(body, Priority.ALWAYS);
    FontIcon bulb = new FontIcon(Material2OutlinedAL.LIGHTBULB);
    bulb.getStyleClass().addAll("icon-20", "icon-accent");
    StackPane tile = new StackPane(bulb);
    tile.getStyleClass().add("mnemonic-tile");
    HBox card = new HBox(12, tile, body);
    card.getStyleClass().add("mnemonic-card");
    card.setId("round-mnemonic");
    visible(card, ai.mnemonicShown());
    return card;
  }

  private static Node chat(
      AiPanelViewModel ai, ObservableDoubleValue scale, TextSelection selection, Region round) {
    Label hint = label(ai.chatHint(), "muted");
    hint.setWrapText(true);
    ObservableObjectValue<List<FollowUpRow>> followUps = ai.followUps();
    visible(hint, Bindings.createBooleanBinding(() -> followUps.get().isEmpty(), followUps));
    BorderPane messages = new BorderPane();
    messages
        .centerProperty()
        .bind(
            Bindings.createObjectBinding(
                () -> {
                  VBox bubbles = new VBox(8);
                  for (int index = 0; index < followUps.get().size(); index++) {
                    FollowUpRow followUp = followUps.get().get(index);
                    bubbles.getChildren().add(questionBubble(followUp.question()));
                    bubbles.getChildren().add(reply(ai, followUp, index, scale.get(), selection));
                  }
                  return bubbles;
                },
                followUps,
                scale));
    ScrollPane history = new ScrollPane(messages);
    history.setId("round-chat-history");
    history.setFitToWidth(true);
    history.getStyleClass().add("round-scroll");
    history.maxHeightProperty().bind(round.heightProperty().multiply(CHAT_HEIGHT_SHARE));
    ScrollToEnd.follow(history, followUps);
    TextField field = new TextField();
    field.setId("round-chat-field");
    field.getStyleClass().add("ai-field");
    field.promptTextProperty().bind(ai.chatPrompt());
    field.textProperty().bindBidirectional(ai.draft());
    field.setOnAction(event -> ai.send());
    field.setOnKeyPressed(event -> ai.typedInChat());
    HBox.setHgrow(field, Priority.ALWAYS);
    FontIcon sendIcon = new FontIcon(Material2OutlinedMZ.SEND);
    sendIcon.getStyleClass().addAll("icon-18", "icon-on-accent");
    Button send = new Button(null, sendIcon);
    send.setId("round-chat-send");
    send.getStyleClass().addAll(Styles.ACCENT, "ai-send");
    send.setFocusTraversable(false);
    send.disableProperty().bind(ai.sendDisabled());
    send.setOnAction(event -> {
      ai.send();
      ai.focusChat(true);
    });
    Tooltip.install(send, tooltip(ai.sendText()));
    HBox fieldRow = new HBox(8, field, send);
    fieldRow.setAlignment(Pos.CENTER);
    VBox chat = new VBox(10, label(ai.chatTitle(), "mnemonic-caption"), hint, history, fieldRow);
    chat.getStyleClass().add("chat-card");
    chat.setId("round-chat");
    visible(chat, ai.chatShown());
    ChatFocus.follow(field, round, ai.chatFocused(), chat.visibleProperty(), ai::focusChat);
    return chat;
  }

  private static Node questionBubble(String text) {
    Label question = new Label(text);
    question.setWrapText(true);
    question.getStyleClass().add("chat-bubble-text");
    return bubble(question, "user", Pos.CENTER_RIGHT);
  }

  private static Node reply(
      AiPanelViewModel ai, FollowUpRow followUp, int index, double scale, TextSelection selection) {
    if (followUp.pending()) {
      return bubble(new Label("…"), "model", Pos.CENTER_LEFT);
    }
    if (!followUp.failed()) {
      return bubble(
          new AnswerText(followUp.reply(), scale * BUBBLE_TEXT_SCALE, AnswerText.WHOLE, selection),
          "model",
          Pos.CENTER_LEFT);
    }
    FontIcon icon = new FontIcon(Material2OutlinedAL.ERROR_OUTLINE);
    icon.getStyleClass().addAll("icon-18", "icon-danger");
    Label error = label(ai.followUpFailedText(), "chat-error");
    error.setWrapText(true);
    Tooltip.install(error, new Tooltip(followUp.error()));
    FontIcon retryIcon = new FontIcon(Material2OutlinedMZ.REFRESH);
    retryIcon.getStyleClass().add("icon-18");
    Button retry = new Button(null, retryIcon);
    retry.textProperty().bind(ai.retryText());
    retry.getStyleClass().add(Styles.SMALL);
    retry.setFocusTraversable(false);
    retry.disableProperty().bind(ai.retryFollowUpDisabled());
    retry.setOnAction(event -> ai.retryFollowUp(index));
    HBox failed = new HBox(8, icon, error, retry);
    failed.setAlignment(Pos.CENTER_LEFT);
    return bubble(failed, "model", Pos.CENTER_LEFT);
  }

  private static Node bubble(Node content, String side, Pos alignment) {
    StackPane bubble = new StackPane(content);
    bubble.setAlignment(Pos.CENTER_LEFT);
    bubble.getStyleClass().addAll("chat-bubble", side);
    bubble.setMaxWidth(BUBBLE_MAX_WIDTH);
    HBox row = new HBox(bubble);
    row.setAlignment(alignment);
    return row;
  }

  private static Tooltip tooltip(ObservableStringValue text) {
    Tooltip tooltip = new Tooltip();
    tooltip.textProperty().bind(text);
    return tooltip;
  }

  private static Node controls(RoundViewModel viewModel) {
    Button previous = new KeyButton(viewModel.previousKey(), viewModel.previousText());
    previous.setId("round-previous");
    previous.disableProperty().bind(viewModel.previousDisabled());
    previous.setOnAction(event -> viewModel.previous());
    Button next = new KeyButton(viewModel.nextKey(), viewModel.nextText());
    next.setId("round-next");
    next.setOnAction(event -> viewModel.next());
    Button end = new KeyButton(viewModel.endKey(), viewModel.endText());
    end.setId("round-end");
    end.setOnAction(event -> viewModel.askToEnd());
    HBox controls = new HBox(22, previous, next, end);
    controls.setAlignment(Pos.CENTER);
    return controls;
  }

  private static Node confirmation(RoundViewModel viewModel) {
    Button end = new KeyButton(viewModel.confirmKey(), viewModel.endText());
    end.setId("round-confirm-end");
    end.setOnAction(event -> viewModel.end());
    HighlightOutline.showWithAccent(end, viewModel.endHighlighted());
    Button cancel = new KeyButton(viewModel.endKey(), viewModel.cancelText());
    cancel.setId("round-confirm-cancel");
    cancel.setOnAction(event -> viewModel.cancelEnd());
    HighlightOutline.showWithAccent(cancel, viewModel.cancelHighlighted());
    HBox buttons = new HBox(10, cancel, end);
    buttons.setAlignment(Pos.CENTER_RIGHT);
    VBox panel = new VBox(18, label(viewModel.confirmQuestion(), "confirm-question"), buttons);
    panel.getStyleClass().add("overlay-panel");
    panel.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
    panel.setOnMouseClicked(Event::consume);
    StackPane backdrop = new StackPane(panel);
    backdrop.setId("round-confirmation");
    backdrop.getStyleClass().add("overlay");
    backdrop.visibleProperty().bind(viewModel.confirming());
    backdrop.setOnMouseClicked(event -> viewModel.cancelEnd());
    return backdrop;
  }

  private static void zoom(Node node, RoundViewModel viewModel) {
    ObservableDoubleValue scale = viewModel.zoomScale();
    node.styleProperty()
        .bind(
            Bindings.createStringBinding(
                () -> String.format(Locale.ROOT, "-fx-font-size: %.2fem;", scale.get()), scale));
  }

  private static void visible(Node node, ObservableBooleanValue shown) {
    node.visibleProperty().bind(shown);
    node.managedProperty().bind(node.visibleProperty());
  }

  private static Label label(ObservableStringValue text, String styleClass) {
    Label label = new Label();
    label.getStyleClass().add(styleClass);
    label.textProperty().bind(text);
    return label;
  }
}
