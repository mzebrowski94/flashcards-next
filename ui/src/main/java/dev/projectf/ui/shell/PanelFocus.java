package dev.projectf.ui.shell;

import java.util.ArrayList;
import java.util.List;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.BooleanPropertyBase;
import javafx.beans.property.ObjectPropertyBase;
import javafx.beans.value.ObservableBooleanValue;
import javafx.scene.Node;
import org.jspecify.annotations.Nullable;

final class PanelFocus extends ObjectPropertyBase<@Nullable Node> {

  private final Node screen;

  private PanelFocus(Node screen) {
    this.screen = screen;
  }

  static void follow(
      Node screen, BooleanProperty modePanel, Node tree, Node modes, List<Field> fields) {
    List<Observable> dependencies =
        new ArrayList<>(List.of(screen.sceneProperty(), tree.visibleProperty(), modePanel));
    fields.forEach(field -> dependencies.add(field.highlighted()));
    PanelFocus focus = new PanelFocus(screen);
    screen.getProperties().put(PanelFocus.class, focus);
    focus.bind(
        Bindings.createObjectBinding(
            () -> {
              if (screen.getScene() == null) {
                return null;
              }
              if (!modePanel.get()) {
                return tree.isVisible() ? tree : null;
              }
              return fields.stream()
                  .filter(field -> field.highlighted().get())
                  .<Node>map(Field::node)
                  .findFirst()
                  .orElse(modes);
            },
            dependencies.toArray(Observable[]::new)));
    Entered.on(tree, tree.focusedProperty(), () -> modePanel.set(false));
    Entered.on(modes, modes.focusWithinProperty(), () -> modePanel.set(true));
  }

  @Override
  protected void invalidated() {
    Node target = get();
    if (target != null && !target.isFocused()) {
      target.requestFocus();
    }
  }

  @Override
  public Object getBean() {
    return screen;
  }

  @Override
  public String getName() {
    return "panelFocus";
  }

  record Field(ObservableBooleanValue highlighted, Node node) {}

  private static final class Entered extends BooleanPropertyBase {

    private final Node panel;
    private final Runnable entered;

    private Entered(Node panel, Runnable entered) {
      this.panel = panel;
      this.entered = entered;
    }

    static void on(Node panel, ObservableBooleanValue focused, Runnable entered) {
      Entered follower = new Entered(panel, entered);
      panel.getProperties().put(Entered.class, follower);
      follower.bind(focused);
    }

    @Override
    protected void invalidated() {
      if (get()) {
        entered.run();
      }
    }

    @Override
    public Object getBean() {
      return panel;
    }

    @Override
    public String getName() {
      return "focusEntered";
    }
  }
}
