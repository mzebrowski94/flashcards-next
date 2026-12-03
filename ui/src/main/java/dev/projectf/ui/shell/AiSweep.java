package dev.projectf.ui.shell;

import java.util.List;
import javafx.animation.Animation;
import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.RotateTransition;
import javafx.beans.property.BooleanPropertyBase;
import javafx.beans.value.ObservableBooleanValue;
import javafx.scene.Node;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import org.jspecify.annotations.Nullable;

final class AiSweep extends BooleanPropertyBase {

  private static final double TURN_NANOS = 2.4e9;
  private static final Duration FADE_IN = Duration.millis(180);
  private static final Duration FADE_OUT = Duration.millis(320);
  private static final Duration GEAR_TURN = Duration.millis(1600);

  private final Rectangle border = new Rectangle();
  private final Rectangle accent = probe("ai-sweep-accent");
  private final Rectangle cyan = probe("ai-sweep-cyan");
  private final Rectangle violet = probe("ai-sweep-violet");
  private final FadeTransition fade = new FadeTransition();
  private final RotateTransition spin;
  private final @Nullable Node gear;
  private final AnimationTimer timer =
      new AnimationTimer() {
        @Override
        public void handle(long now) {
          sweep(now);
        }
      };

  AiSweep(Region target, @Nullable Node gear, ObservableBooleanValue loading) {
    this.gear = gear;
    border.getStyleClass().add("ai-sweep");
    border.setManaged(false);
    border.setMouseTransparent(true);
    border.setOpacity(0);
    border.widthProperty().bind(target.widthProperty());
    border.heightProperty().bind(target.heightProperty());
    border.getProperties().put(AiSweep.class, this);
    fade.setNode(border);
    fade.setInterpolator(Interpolator.EASE_OUT);
    spin = new RotateTransition(GEAR_TURN, gear);
    spin.setByAngle(360);
    spin.setInterpolator(Interpolator.LINEAR);
    spin.setCycleCount(Animation.INDEFINITE);
    bind(loading);
  }

  Node border() {
    return border;
  }

  List<Node> probes() {
    return List.of(accent, cyan, violet);
  }

  @Override
  protected void invalidated() {
    boolean on = get();
    fade.stop();
    fade.setDuration(on ? FADE_IN : FADE_OUT);
    fade.setToValue(on ? 1 : 0);
    if (on) {
      fade.setOnFinished(null);
      timer.start();
      if (gear != null) {
        spin.play();
      }
    } else {
      fade.setOnFinished(event -> timer.stop());
      spin.stop();
      if (gear != null) {
        gear.setRotate(0);
      }
    }
    fade.play();
  }

  private void sweep(long now) {
    double angle = 2 * Math.PI * (now % (long) TURN_NANOS) / TURN_NANOS;
    double x = Math.cos(angle) / 2;
    double y = Math.sin(angle) / 2;
    Color start = colour(accent);
    border.setStroke(
        new LinearGradient(
            0.5 - x,
            0.5 - y,
            0.5 + x,
            0.5 + y,
            true,
            CycleMethod.NO_CYCLE,
            new Stop(0, start),
            new Stop(0.35, colour(cyan)),
            new Stop(0.65, colour(violet)),
            new Stop(1, start)));
  }

  private static Color colour(Rectangle probe) {
    Paint fill = probe.getFill();
    return fill instanceof Color colour ? colour : Color.TRANSPARENT;
  }

  private static Rectangle probe(String styleClass) {
    Rectangle probe = new Rectangle(0, 0);
    probe.getStyleClass().add(styleClass);
    probe.setManaged(false);
    probe.setVisible(false);
    return probe;
  }

  @Override
  public Object getBean() {
    return border;
  }

  @Override
  public String getName() {
    return "loading";
  }
}
