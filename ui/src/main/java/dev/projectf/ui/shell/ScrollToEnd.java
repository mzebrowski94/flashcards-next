package dev.projectf.ui.shell;

import java.util.List;
import javafx.beans.property.ObjectPropertyBase;
import javafx.beans.value.ObservableObjectValue;
import javafx.scene.control.ScrollPane;
import org.jspecify.annotations.Nullable;

final class ScrollToEnd extends ObjectPropertyBase<@Nullable List<?>> {

  private final ScrollPane scroll;

  private ScrollToEnd(ScrollPane scroll) {
    this.scroll = scroll;
  }

  static void follow(ScrollPane scroll, ObservableObjectValue<? extends List<?>> rows) {
    ScrollToEnd end = new ScrollToEnd(scroll);
    scroll.getProperties().put(ScrollToEnd.class, end);
    end.bind(rows);
  }

  @Override
  protected void invalidated() {
    get();
    scroll.applyCss();
    scroll.layout();
    scroll.setVvalue(scroll.getVmax());
  }

  @Override
  public Object getBean() {
    return scroll;
  }

  @Override
  public String getName() {
    return "rows";
  }
}
