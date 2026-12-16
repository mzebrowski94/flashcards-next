package dev.projectf.ui.shell;

import java.util.List;
import javafx.beans.property.ObjectPropertyBase;
import javafx.beans.value.ObservableObjectValue;
import javafx.scene.control.ComboBox;

final class ComboItems extends ObjectPropertyBase<List<String>> {

  private final ComboBox<String> combo;

  private ComboItems(ComboBox<String> combo) {
    super(List.of());
    this.combo = combo;
  }

  static void show(ComboBox<String> combo, ObservableObjectValue<List<String>> items) {
    ComboItems follower = new ComboItems(combo);
    combo.getProperties().put(ComboItems.class, follower);
    follower.bind(items);
  }

  @Override
  protected void invalidated() {
    String typed = combo.getEditor().getText();
    combo.getItems().setAll(get());
    combo.getEditor().setText(typed);
  }

  @Override
  public Object getBean() {
    return combo;
  }

  @Override
  public String getName() {
    return "comboItems";
  }
}
