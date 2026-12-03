package dev.projectf.ui.shell;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.BooleanPropertyBase;
import javafx.beans.value.ObservableBooleanValue;
import javafx.scene.Node;
import javafx.util.Duration;

final class Ticker extends BooleanPropertyBase {

  private static final Duration PERIOD = Duration.millis(200);

  private final Node owner;
  private final Timeline timeline;

  private Ticker(Node owner, ObservableBooleanValue on, Runnable tick) {
    this.owner = owner;
    timeline = new Timeline(new KeyFrame(PERIOD, event -> tick.run()));
    timeline.setCycleCount(Animation.INDEFINITE);
    owner.getProperties().put(Ticker.class, this);
    bind(on);
  }

  static void whileOn(Node owner, ObservableBooleanValue on, Runnable tick) {
    new Ticker(owner, on, tick);
  }

  @Override
  protected void invalidated() {
    if (get()) {
      timeline.play();
    } else {
      timeline.stop();
    }
  }

  @Override
  public Object getBean() {
    return owner;
  }

  @Override
  public String getName() {
    return "ticking";
  }
}
