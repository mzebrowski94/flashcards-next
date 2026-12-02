package dev.projectf.ui.shell;

import dev.projectf.ui.shell.PlainText.Range;
import java.util.List;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import org.jspecify.annotations.Nullable;

final class TextSelection {

  private static final KeyCombination COPY =
      new KeyCodeCombination(KeyCode.C, KeyCombination.SHORTCUT_DOWN);

  private @Nullable Area current;
  private int anchor;
  private int caret;
  private boolean selecting;

  void attach(Node area, PlainText text, List<SelectableFlow> flows) {
    Area target = new Area(text, List.copyOf(flows));
    area.addEventHandler(MouseEvent.MOUSE_PRESSED, event -> press(target, event));
    area.addEventHandler(MouseEvent.MOUSE_DRAGGED, event -> drag(target, event));
    area.addEventHandler(MouseEvent.MOUSE_RELEASED, event -> selecting = false);
  }

  void copyWithShortcut(Node root) {
    root.addEventHandler(
        KeyEvent.KEY_PRESSED,
        event -> {
          if (COPY.match(event) && copy()) {
            event.consume();
          }
        });
  }

  void clear() {
    if (current != null) {
      anchor = 0;
      caret = 0;
      show(current);
      current = null;
    }
  }

  private boolean copy() {
    if (current == null || anchor == caret) {
      return false;
    }
    ClipboardContent content = new ClipboardContent();
    content.putString(current.text().copy(anchor, caret));
    Clipboard.getSystemClipboard().setContent(content);
    return true;
  }

  private void press(Area area, MouseEvent event) {
    if (event.getButton() != MouseButton.PRIMARY) {
      return;
    }
    selecting = true;
    if (current != area) {
      clear();
      current = area;
    }
    int offset = offsetAt(area, event);
    if (event.getClickCount() == 2) {
      Range word = area.text().word(offset);
      anchor = word.start();
      caret = word.end();
    } else {
      anchor = offset;
      caret = offset;
    }
    show(area);
  }

  private void drag(Area area, MouseEvent event) {
    if (selecting && current == area) {
      caret = offsetAt(area, event);
      show(area);
    }
  }

  private static int offsetAt(Area area, MouseEvent event) {
    PlainText text = area.text();
    for (int block = 0; block < area.flows().size(); block++) {
      SelectableFlow flow = area.flows().get(block);
      Bounds bounds = flow.sceneBounds();
      int start = text.blockStart(block);
      if (event.getSceneY() < bounds.getMinY()) {
        return start;
      }
      if (event.getSceneY() <= bounds.getMaxY()) {
        return start + flow.indexAt(event.getSceneX(), event.getSceneY(), text.blockLength(block));
      }
    }
    return text.length();
  }

  private void show(Area area) {
    PlainText text = area.text();
    int start = Math.min(anchor, caret);
    int end = Math.max(anchor, caret);
    for (int block = 0; block < area.flows().size(); block++) {
      int blockStart = text.blockStart(block);
      int length = text.blockLength(block);
      area.flows()
          .get(block)
          .select(
              Math.clamp(start - blockStart, 0, length), Math.clamp(end - blockStart, 0, length));
    }
  }

  private static final class Area {

    private final PlainText text;
    private final List<SelectableFlow> flows;

    Area(PlainText text, List<SelectableFlow> flows) {
      this.text = text;
      this.flows = flows;
    }

    PlainText text() {
      return text;
    }

    List<SelectableFlow> flows() {
      return flows;
    }
  }
}
