package dev.projectf.ui.shell;

import dev.projectf.viewmodel.shell.RoundViewModel;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.ListView;
import javafx.scene.layout.StackPane;

public final class RoundView {

  private final StackPane root = new StackPane();

  public RoundView(RoundViewModel viewModel) {
    ListView<String> questions = new ListView<>();
    questions.setId("round-questions");
    questions.itemsProperty().bind(viewModel.questions().map(FXCollections::observableArrayList));
    root.getChildren().add(questions);
    root.setPadding(new Insets(22));
    root.getStyleClass().add("content");
  }

  public Parent root() {
    return root;
  }
}
