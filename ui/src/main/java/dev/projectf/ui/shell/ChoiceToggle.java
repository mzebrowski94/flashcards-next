package dev.projectf.ui.shell;

import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableStringValue;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;

final class ChoiceToggle extends ToggleButton {

  ChoiceToggle(
      Node graphic, ObservableBooleanValue chosen, ObservableStringValue text, Runnable choose) {
    setGraphic(graphic);
    getStyleClass().add("choice-toggle");
    selectedProperty().bind(chosen);
    accessibleTextProperty().bind(text);
    Tooltip tooltip = new Tooltip();
    tooltip.textProperty().bind(text);
    setTooltip(tooltip);
    setOnAction(event -> choose.run());
  }

  @Override
  public void fire() {
    if (!isDisabled()) {
      fireEvent(new ActionEvent());
    }
  }
}
