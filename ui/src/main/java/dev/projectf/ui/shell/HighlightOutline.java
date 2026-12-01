package dev.projectf.ui.shell;

import javafx.beans.property.BooleanPropertyBase;
import javafx.beans.value.ObservableBooleanValue;
import javafx.css.PseudoClass;
import javafx.scene.Node;

final class HighlightOutline extends BooleanPropertyBase {

  private static final PseudoClass HIGHLIGHTED = PseudoClass.getPseudoClass("highlighted");

  private final Node choice;

  private HighlightOutline(Node choice) {
    this.choice = choice;
  }

  static void show(Node choice, ObservableBooleanValue highlighted) {
    HighlightOutline outline = new HighlightOutline(choice);
    choice.getProperties().put(HighlightOutline.class, outline);
    outline.bind(highlighted);
  }

  @Override
  protected void invalidated() {
    choice.pseudoClassStateChanged(HIGHLIGHTED, get());
  }

  @Override
  public Object getBean() {
    return choice;
  }

  @Override
  public String getName() {
    return "highlighted";
  }
}
