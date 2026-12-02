package dev.projectf.ui.shell;

import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Path;
import javafx.scene.text.TextFlow;

final class SelectableFlow extends StackPane {

  private final TextFlow flow;
  private final Path shape = new Path();
  private int start;
  private int end;

  SelectableFlow(TextFlow flow) {
    this.flow = flow;
    shape.getStyleClass().add("text-selection");
    shape.setManaged(false);
    shape.layoutXProperty().bind(flow.layoutXProperty());
    shape.layoutYProperty().bind(flow.layoutYProperty());
    flow.setCursor(Cursor.TEXT);
    setAlignment(Pos.TOP_LEFT);
    getChildren().addAll(shape, flow);
  }

  TextFlow flow() {
    return flow;
  }

  int indexAt(double sceneX, double sceneY, int length) {
    Point2D point = flow.sceneToLocal(sceneX, sceneY);
    return Math.clamp(flow.getHitInfo(point).getInsertionIndex(), 0, length);
  }

  Bounds sceneBounds() {
    return flow.localToScene(flow.getLayoutBounds());
  }

  void select(int from, int to) {
    start = from;
    end = to;
    redraw();
  }

  @Override
  protected void layoutChildren() {
    super.layoutChildren();
    redraw();
  }

  private void redraw() {
    if (start < end) {
      shape.getElements().setAll(flow.getRangeShape(start, end, true));
    } else {
      shape.getElements().clear();
    }
  }
}
