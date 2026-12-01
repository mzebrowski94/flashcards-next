package dev.projectf.ui.shell;

import atlantafx.base.theme.Styles;
import dev.projectf.viewmodel.shell.CoveredDeck;
import dev.projectf.viewmodel.shell.RoundSummaryViewModel;
import java.util.List;
import javafx.beans.value.ObservableStringValue;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public final class RoundSummaryView {

  private static final double COLUMN_MAX_WIDTH = 760;

  private final StackPane root = new StackPane();

  public RoundSummaryView(RoundSummaryViewModel viewModel) {
    VBox column = new VBox(16, decks(viewModel), stats(viewModel), buttons(viewModel));
    column.setMaxWidth(COLUMN_MAX_WIDTH);
    column.setPadding(new Insets(28, 22, 22, 22));
    root.getChildren().add(column);
    root.getStyleClass().add("content");
  }

  public Parent root() {
    return root;
  }

  private static Node stats(RoundSummaryViewModel viewModel) {
    HBox stats =
        new HBox(
            16,
            stat(viewModel.modeTitle(), viewModel.mode(), "summary-mode"),
            stat(viewModel.cardsTitle(), viewModel.cards(), "summary-cards"),
            stat(viewModel.timeTitle(), viewModel.time(), "summary-time"));
    stats.setFillHeight(true);
    return stats;
  }

  private static Node stat(ObservableStringValue title, ObservableStringValue value, String id) {
    Label shown = label(value, "stat-value");
    shown.setId(id);
    VBox tile = new VBox(6, label(title, "panel-title"), shown);
    tile.getStyleClass().add("panel");
    tile.setMaxWidth(Double.MAX_VALUE);
    HBox.setHgrow(tile, Priority.ALWAYS);
    return tile;
  }

  private static Node decks(RoundSummaryViewModel viewModel) {
    BorderPane list = new BorderPane();
    list.setId("summary-decks");
    list.centerProperty().bind(viewModel.decks().map(RoundSummaryView::deckList));
    ScrollPane scroll = new ScrollPane(list);
    scroll.setFitToWidth(true);
    scroll.getStyleClass().add("round-scroll");
    VBox panel = new VBox(10, label(viewModel.decksTitle(), "panel-title"), scroll);
    panel.getStyleClass().add("panel");
    VBox.setVgrow(panel, Priority.ALWAYS);
    return panel;
  }

  private static Node deckList(List<CoveredDeck> decks) {
    VBox list = new VBox(4);
    decks.forEach(deck -> list.getChildren().add(deckRow(deck)));
    list.getStyleClass().add("summary-decks");
    return list;
  }

  private static Node deckRow(CoveredDeck deck) {
    Label path = new Label(deck.categoryPath() + " ›");
    path.getStyleClass().add("summary-deck-path");
    path.setVisible(!deck.categoryPath().isEmpty());
    path.setManaged(path.isVisible());
    Label name = new Label(deck.name());
    name.getStyleClass().add("summary-deck-name");
    Label count = new Label(deck.cardCount());
    count.getStyleClass().add("count-pill");
    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    HBox row = new HBox(6, path, name, spacer, count);
    row.setAlignment(Pos.CENTER_LEFT);
    row.getStyleClass().add("summary-deck");
    return row;
  }

  private static Node buttons(RoundSummaryViewModel viewModel) {
    Button again = new KeyButton(viewModel.againKey(), viewModel.againText());
    again.setId("summary-again");
    again.getStyleClass().remove(Styles.FLAT);
    again.getStyleClass().add(Styles.ACCENT);
    again.setOnAction(event -> viewModel.again());
    HighlightOutline.show(again, viewModel.againHighlighted());
    Button change = new KeyButton(viewModel.changeMaterialsKey(), viewModel.changeMaterialsText());
    change.setId("summary-change-materials");
    change.setOnAction(event -> viewModel.changeMaterials());
    HighlightOutline.show(change, viewModel.changeMaterialsHighlighted());
    Button menu = new KeyButton(viewModel.mainMenuKey(), viewModel.mainMenuText());
    menu.setId("summary-main-menu");
    menu.setOnAction(event -> viewModel.mainMenu());
    HighlightOutline.show(menu, viewModel.mainMenuHighlighted());
    HBox buttons = new HBox(22, again, change, menu);
    buttons.setAlignment(Pos.CENTER);
    return buttons;
  }

  private static Label label(ObservableStringValue text, String styleClass) {
    Label label = new Label();
    label.getStyleClass().add(styleClass);
    label.textProperty().bind(text);
    return label;
  }
}
