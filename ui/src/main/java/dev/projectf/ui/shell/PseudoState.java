package dev.projectf.ui.shell;

import javafx.beans.property.BooleanPropertyBase;
import javafx.beans.value.ObservableBooleanValue;
import javafx.css.PseudoClass;
import javafx.scene.Node;

final class PseudoState extends BooleanPropertyBase {

  private final Node node;
  private final PseudoClass state;

  private PseudoState(Node node, PseudoClass state) {
    this.node = node;
    this.state = state;
  }

  static void bind(Node node, PseudoClass state, ObservableBooleanValue on) {
    PseudoState pseudoState = new PseudoState(node, state);
    node.getProperties().put(state, pseudoState);
    pseudoState.bind(on);
  }

  @Override
  protected void invalidated() {
    node.pseudoClassStateChanged(state, get());
  }

  @Override
  public Object getBean() {
    return node;
  }

  @Override
  public String getName() {
    return state.getPseudoClassName();
  }
}
