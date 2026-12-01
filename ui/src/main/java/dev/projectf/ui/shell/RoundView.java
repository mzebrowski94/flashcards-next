package dev.projectf.ui.shell;

import atlantafx.base.theme.Styles;
import dev.projectf.viewmodel.shell.RoundViewModel;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableStringValue;
import javafx.event.Event;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public final class RoundView {

  private static final double COLUMN_MAX_WIDTH = 1000;

  private final StackPane root = new StackPane();

  public RoundView(RoundViewModel viewModel) {
    VBox column =
        new VBox(
            16,
            meta(viewModel),
            progress(viewModel),
            questionCard(viewModel),
            answer(viewModel),
            controls(viewModel));
    column.setMaxWidth(COLUMN_MAX_WIDTH);
    column.setPadding(new Insets(20, 22, 22, 22));
    root.getChildren().addAll(column, confirmation(viewModel));
    root.getStyleClass().add("content");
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

  private static Node questionCard(RoundViewModel viewModel) {
    Label question = label(viewModel.question(), "round-question");
    question.setId("round-question");
    question.setWrapText(true);
    VBox card = new VBox(question);
    card.getStyleClass().add("panel");
    return card;
  }

  private static Node answer(RoundViewModel viewModel) {
    Label answer = label(viewModel.answer(), "answer-text");
    answer.setId("round-answer");
    answer.setWrapText(true);
    visible(answer, viewModel.revealed());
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
    ScrollPane scroll = new ScrollPane(card);
    scroll.setFitToWidth(true);
    scroll.getStyleClass().add("round-scroll");
    VBox.setVgrow(scroll, Priority.ALWAYS);
    return scroll;
  }

  private static Node controls(RoundViewModel viewModel) {
    Button previous = keyButton(viewModel.previousKey(), viewModel.previousText());
    previous.setId("round-previous");
    previous.disableProperty().bind(viewModel.previousDisabled());
    previous.setOnAction(event -> viewModel.previous());
    Button next = keyButton(viewModel.nextKey(), viewModel.nextText());
    next.setId("round-next");
    next.setOnAction(event -> viewModel.next());
    Button end = keyButton(viewModel.endKey(), viewModel.endText());
    end.setId("round-end");
    end.setOnAction(event -> viewModel.askToEnd());
    HBox controls = new HBox(22, previous, next, end);
    controls.setAlignment(Pos.CENTER);
    return controls;
  }

  private static Node confirmation(RoundViewModel viewModel) {
    Button end = keyButton(viewModel.confirmKey(), viewModel.endText());
    end.setId("round-confirm-end");
    end.getStyleClass().remove(Styles.FLAT);
    end.getStyleClass().add(Styles.ACCENT);
    end.setOnAction(event -> viewModel.end());
    Button cancel = keyButton(viewModel.endKey(), viewModel.cancelText());
    cancel.setId("round-confirm-cancel");
    cancel.setOnAction(event -> viewModel.cancelEnd());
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

  private static Button keyButton(String key, ObservableStringValue text) {
    HBox graphic = new HBox(8, new KeyBadge(key), label(text, "key-button-label"));
    graphic.setAlignment(Pos.CENTER_LEFT);
    Button button = new Button(null, graphic);
    button.getStyleClass().add(Styles.FLAT);
    button.accessibleTextProperty().bind(text);
    return button;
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
