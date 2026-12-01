package dev.projectf.ui.shell;

import dev.projectf.viewmodel.shell.SessionSetupViewModel;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

public final class SessionSetupView {

  private final StackPane root = new StackPane();

  public SessionSetupView(SessionSetupViewModel viewModel) {
    Label library = new Label();
    library.setId("library-path");
    library.getStyleClass().add("hero-sub");
    library.textProperty().bind(viewModel.libraryPath());
    root.getChildren().add(library);
    root.getStyleClass().add("content");
  }

  public Parent root() {
    return root;
  }
}
