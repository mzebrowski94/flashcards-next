package dev.projectf.ui.shell;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.IntegerPropertyBase;
import javafx.beans.value.ObservableIntegerValue;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.util.Duration;

final class Glide extends IntegerPropertyBase {

  private static final Duration LENGTH = Duration.millis(260);

  private final ScrollPane scroll;
  private final Node part;
  private final Timeline timeline = new Timeline();
  private int seen;

  private Glide(ScrollPane scroll, Node part) {
    this.scroll = scroll;
    this.part = part;
  }

  static void to(Node part, ScrollPane scroll, ObservableIntegerValue landings) {
    Glide glide = new Glide(scroll, part);
    glide.seen = landings.get();
    part.getProperties().put(Glide.class, glide);
    glide.bind(landings);
  }

  @Override
  protected void invalidated() {
    int landed = get();
    if (landed == seen) {
      return;
    }
    seen = landed;
    scroll.applyCss();
    scroll.layout();
    double content = scroll.getContent().getLayoutBounds().getHeight();
    double viewport = scroll.getViewportBounds().getHeight();
    double range = content - viewport;
    if (range <= 0) {
      return;
    }
    double top = part.getBoundsInParent().getMinY();
    double bottom = part.getBoundsInParent().getMaxY();
    double shownTop = scroll.getVvalue() * range;
    double target = Math.min(top, Math.max(shownTop, bottom - viewport));
    timeline.stop();
    timeline
        .getKeyFrames()
        .setAll(
            new KeyFrame(
                LENGTH,
                new KeyValue(
                    scroll.vvalueProperty(),
                    Math.clamp(target / range, 0.0, 1.0),
                    Interpolator.EASE_BOTH)));
    timeline.play();
  }

  @Override
  public Object getBean() {
    return part;
  }

  @Override
  public String getName() {
    return "landings";
  }
}
