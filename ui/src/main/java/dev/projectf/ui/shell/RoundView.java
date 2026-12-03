package dev.projectf.ui.shell;

import atlantafx.base.theme.Styles;
import dev.projectf.viewmodel.shell.AiAction;
import dev.projectf.viewmodel.shell.AiPanelViewModel;
import dev.projectf.viewmodel.shell.AnswerTab;
import dev.projectf.viewmodel.shell.RoundViewModel;
import java.util.List;
import java.util.Locale;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableDoubleValue;
import javafx.beans.value.ObservableIntegerValue;
import javafx.beans.value.ObservableObjectValue;
import javafx.beans.value.ObservableStringValue;
import javafx.event.Event;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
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

public final class RoundView {

  private static final double COLUMN_MAX_WIDTH = 1000;
  private static final double QUESTION_SIZE = 24;

  private final StackPane root = new StackPane();

  public RoundView(RoundViewModel viewModel) {
    TextSelection selection = new TextSelection();
    VBox column =
        new VBox(
            16,
            meta(viewModel),
            progress(viewModel),
            questionCard(viewModel, selection),
            answer(viewModel, selection),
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

  private static Node answer(RoundViewModel viewModel, TextSelection selection) {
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
    hint.setAlignment(Pos.CENTER);
    hint.setPadding(new Insets(30));
    hint.visibleProperty().bind(answer.visibleProperty().not());
    hint.managedProperty().bind(hint.visibleProperty());
    StackPane body = new StackPane(answer, hint);
    body.setAlignment(Pos.TOP_LEFT);
    HBox.setHgrow(body, Priority.ALWAYS);
    Region edge = new Region();
    edge.getStyleClass().add("answer-edge");
    HBox card = new HBox(14, edge, body);
    card.getStyleClass().add("answer-card");
    Node mnemonic = mnemonic(ai, scale, selection);
    VBox parts = new VBox(12, card, mnemonic);
    ScrollPane scroll = new ScrollPane(parts);
    scroll.setFitToWidth(true);
    Glide.to(mnemonic, scroll, ai.landings(AiAction.MNEMONIC));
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
    visible(bar, Bindings.createBooleanBinding(() -> !tabs.get().isEmpty(), tabs));
    return bar;
  }

  private static Node mnemonic(
      AiPanelViewModel ai, ObservableDoubleValue scale, TextSelection selection) {
    ObservableStringValue markdown = ai.mnemonic();
    BorderPane text = new BorderPane();
    text.centerProperty()
        .bind(
            Bindings.createObjectBinding(
                () -> new AnswerText(markdown.get(), scale.get(), AnswerText.WHOLE, selection),
                markdown,
                scale));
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
