package dev.projectf.ui.shell;

import javafx.beans.property.BooleanPropertyBase;
import javafx.scene.Node;

final class FieldLeft extends BooleanPropertyBase {

  private final Node field;
  private final Runnable left;
  private boolean wasFocused;

  private FieldLeft(Node field, Runnable left) {
    this.field = field;
    this.left = left;
  }

  static void on(Node field, Runnable left) {
    FieldLeft follower = new FieldLeft(field, left);
    field.getProperties().put(FieldLeft.class, follower);
    follower.bind(field.focusedProperty());
  }

  @Override
  protected void invalidated() {
    boolean focused = get();
    if (wasFocused && !focused) {
      left.run();
    }
    wasFocused = focused;
  }

  @Override
  public Object getBean() {
    return field;
  }

  @Override
  public String getName() {
    return "fieldLeft";
  }
}
