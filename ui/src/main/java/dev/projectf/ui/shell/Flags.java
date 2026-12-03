package dev.projectf.ui.shell;

import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableBooleanValue;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeType;

final class Flags {

  private static final double WIDTH = 27;
  private static final double HEIGHT = 18;
  private static final double ARC = 6;

  private Flags() {}

  static Node polish() {
    Rectangle white = new Rectangle(WIDTH, HEIGHT / 2, Color.WHITE);
    Rectangle red = rectangle(0, HEIGHT / 2, WIDTH, HEIGHT / 2, Color.web("#dc143c"));
    return framed(new Group(white, red));
  }

  static Node unitedKingdom() {
    Color white = Color.WHITE;
    Color red = Color.web("#c8102e");
    return framed(
        new Group(
            new Rectangle(WIDTH, HEIGHT, Color.web("#012169")),
            line(0, 0, WIDTH, HEIGHT, white, 3.6),
            line(0, HEIGHT, WIDTH, 0, white, 3.6),
            line(0, 0, WIDTH, HEIGHT, red, 1.2),
            line(0, HEIGHT, WIDTH, 0, red, 1.2),
            rectangle(0, HEIGHT / 2 - 3, WIDTH, 6, white),
            rectangle(WIDTH / 2 - 3, 0, 6, HEIGHT, white),
            rectangle(0, HEIGHT / 2 - 1.8, WIDTH, 3.6, red),
            rectangle(WIDTH / 2 - 1.8, 0, 3.6, HEIGHT, red)));
  }

  static StackPane polishOrEnglish(ObservableBooleanValue polish) {
    Node polishFlag = polish();
    Node englishFlag = unitedKingdom();
    polishFlag.visibleProperty().bind(polish);
    englishFlag.visibleProperty().bind(Bindings.not(polish));
    return new StackPane(polishFlag, englishFlag);
  }

  private static Node framed(Group flag) {
    Rectangle clip = new Rectangle(WIDTH, HEIGHT);
    clip.setArcWidth(ARC);
    clip.setArcHeight(ARC);
    flag.setClip(clip);
    Rectangle border = new Rectangle(WIDTH, HEIGHT, Color.TRANSPARENT);
    border.setArcWidth(ARC);
    border.setArcHeight(ARC);
    border.setStroke(Color.rgb(0, 0, 0, 0.2));
    border.setStrokeType(StrokeType.INSIDE);
    return new Group(flag, border);
  }

  private static Line line(double x1, double y1, double x2, double y2, Color colour, double width) {
    Line line = new Line(x1, y1, x2, y2);
    line.setStroke(colour);
    line.setStrokeWidth(width);
    return line;
  }

  private static Rectangle rectangle(
      double x, double y, double width, double height, Color colour) {
    Rectangle rectangle = new Rectangle(width, height, colour);
    rectangle.setX(x);
    rectangle.setY(y);
    return rectangle;
  }
}
