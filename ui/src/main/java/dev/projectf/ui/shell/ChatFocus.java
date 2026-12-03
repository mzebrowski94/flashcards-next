package dev.projectf.ui.shell;

import java.util.function.Consumer;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanPropertyBase;
import javafx.beans.value.ObservableBooleanValue;
import javafx.scene.Node;

final class ChatFocus extends BooleanPropertyBase {

  private final Node field;
  private final Node round;

  private ChatFocus(Node field, Node round) {
    this.field = field;
    this.round = round;
  }

  static void follow(
      Node field,
      Node round,
      ObservableBooleanValue wanted,
      ObservableBooleanValue shown,
      Consumer<Boolean> focused) {
    ChatFocus focus = new ChatFocus(field, round);
    field.getProperties().put(ChatFocus.class, focus);
    focus.bind(Bindings.and(wanted, shown));
    Reported reported = new Reported(field, focused);
    field.getProperties().put(Reported.class, reported);
    reported.bind(field.focusedProperty());
  }

  @Override
  protected void invalidated() {
    if (get() && !field.isFocused()) {
      field.requestFocus();
    } else if (!get() && field.isFocused()) {
      round.requestFocus();
    }
  }

  @Override
  public Object getBean() {
    return field;
  }

  @Override
  public String getName() {
    return "chatFocus";
  }

  private static final class Reported extends BooleanPropertyBase {

    private final Node field;
    private final Consumer<Boolean> focused;

    private Reported(Node field, Consumer<Boolean> focused) {
      this.field = field;
      this.focused = focused;
    }

    @Override
    protected void invalidated() {
      focused.accept(get());
    }

    @Override
    public Object getBean() {
      return field;
    }

    @Override
    public String getName() {
      return "focusReported";
    }
  }
}
