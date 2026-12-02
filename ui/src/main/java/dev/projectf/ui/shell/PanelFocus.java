package dev.projectf.ui.shell;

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
      Node screen,
      BooleanProperty modePanel,
      ObservableBooleanValue onQuizCount,
      Node tree,
      Node modes,
      Node quizCount) {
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
              return onQuizCount.get() ? quizCount : modes;
            },
            screen.sceneProperty(),
            tree.visibleProperty(),
            modePanel,
            onQuizCount));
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
