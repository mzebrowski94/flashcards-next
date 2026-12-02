package dev.projectf.ui.shell;

import atlantafx.base.theme.Styles;
import javafx.beans.value.ObservableStringValue;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

public final class KeyButton extends Button {

  public KeyButton(String key, ObservableStringValue text) {
    Label label = new Label();
    label.getStyleClass().add("key-button-label");
    label.textProperty().bind(text);
    HBox graphic = new HBox(8, new KeyBadge(key), label);
    graphic.setAlignment(Pos.CENTER_LEFT);
    setGraphic(graphic);
    getStyleClass().addAll(Styles.FLAT, "key-button");
    accessibleTextProperty().bind(text);
  }
}
