package dev.projectf.ui.shell;

import dev.projectf.viewmodel.shell.TreeRowViewModel;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TreeCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import org.jspecify.annotations.Nullable;

final class TreeRowCell extends TreeCell<TreeRowViewModel> {

  private static final PseudoClass CATEGORY = PseudoClass.getPseudoClass("category");

  private final RowCheckBox check = new RowCheckBox();
  private final Label name = new Label();
  private final Label count = new Label();
  private final HBox row;

  TreeRowCell() {
    name.getStyleClass().add("tree-name");
    count.getStyleClass().add("count-pill");
    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    row = new HBox(10, check, name, spacer, count);
    row.setAlignment(Pos.CENTER_LEFT);
    getStyleClass().add("tree-row");
  }

  @Override
  protected void updateItem(@Nullable TreeRowViewModel item, boolean empty) {
    super.updateItem(item, empty);
    check.selectedProperty().unbind();
    check.indeterminateProperty().unbind();
    count.textProperty().unbind();
    setText(null);
    if (empty || item == null) {
      check.toggle = () -> {};
      setGraphic(null);
      return;
    }
    name.setText(item.name());
    pseudoClassStateChanged(CATEGORY, item.isCategory());
    check.selectedProperty().bind(item.checked());
    check.indeterminateProperty().bind(item.indeterminate());
    check.toggle = item::toggle;
    count.textProperty().bind(item.countText());
    setGraphic(row);
  }

  private static final class RowCheckBox extends CheckBox {

    private Runnable toggle = () -> {};

    RowCheckBox() {
      setFocusTraversable(false);
    }

    @Override
    public void fire() {
      if (!isDisabled()) {
        toggle.run();
      }
    }
  }
}
