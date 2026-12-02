package dev.projectf.ui.shell;

import atlantafx.base.theme.Styles;
import javafx.beans.property.BooleanPropertyBase;
import javafx.beans.value.ObservableBooleanValue;
import javafx.css.PseudoClass;
import javafx.scene.Node;

final class HighlightOutline extends BooleanPropertyBase {

  private static final PseudoClass HIGHLIGHTED = PseudoClass.getPseudoClass("highlighted");

  private final Node choice;
  private final boolean accent;

  private HighlightOutline(Node choice, boolean accent) {
    this.choice = choice;
    this.accent = accent;
  }

  static void show(Node choice, ObservableBooleanValue highlighted) {
    bind(new HighlightOutline(choice, false), highlighted);
  }

  static void showWithAccent(Node choice, ObservableBooleanValue highlighted) {
    bind(new HighlightOutline(choice, true), highlighted);
  }

  private static void bind(HighlightOutline outline, ObservableBooleanValue highlighted) {
    outline.choice.getProperties().put(HighlightOutline.class, outline);
    outline.bind(highlighted);
  }

  @Override
  protected void invalidated() {
    boolean on = get();
    choice.pseudoClassStateChanged(HIGHLIGHTED, on);
    if (accent) {
      choice.getStyleClass().removeAll(Styles.ACCENT, Styles.FLAT);
      choice.getStyleClass().add(on ? Styles.ACCENT : Styles.FLAT);
    }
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
