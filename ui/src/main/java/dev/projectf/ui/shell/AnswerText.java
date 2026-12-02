package dev.projectf.ui.shell;

import dev.projectf.ui.shell.AnswerBlock.Kind;
import dev.projectf.ui.shell.AnswerBlock.Span;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

final class AnswerText extends VBox {

  private static final double INDENT = 24;
  private static final double TEXT_SIZE = 17;
  private static final double CODE_SIZE = 15;

  static final int WHOLE = Integer.MAX_VALUE;

  AnswerText(String markdown, double scale, int shownWords, TextSelection selection) {
    super(10);
    List<AnswerBlock> shown = new ArrayList<>();
    List<SelectableFlow> flows = new ArrayList<>();
    for (AnswerBlock block : AnswerMarkdown.blocks(markdown)) {
      AnswerBlock.Hint hint = block.hint(shownWords);
      SelectableFlow flow = new SelectableFlow(flow(hint, scale));
      flows.add(flow);
      getChildren().add(row(block, flow));
      shown.add(new AnswerBlock(block.kind(), block.depth(), block.marker(), hint.shown()));
    }
    selection.attach(this, PlainText.of(shown), flows);
  }

  private static Node row(AnswerBlock block, SelectableFlow flow) {
    Node body = block.kind() == Kind.CODE ? codeBlock(flow) : flow;
    if (block.depth() == 0) {
      return body;
    }
    Label marker = new Label(block.marker());
    marker.getStyleClass().add("answer-marker");
    marker.setMinWidth(INDENT);
    HBox.setHgrow(body, Priority.ALWAYS);
    HBox row = new HBox(4, marker, body);
    row.setAlignment(Pos.BASELINE_LEFT);
    row.setPadding(new Insets(0, 0, 0, (block.depth() - 1) * INDENT));
    return row;
  }

  private static TextFlow flow(AnswerBlock.Hint hint, double scale) {
    TextFlow flow = new TextFlow();
    flow.getStyleClass().add("answer-flow");
    for (Span span : hint.shown()) {
      flow.getChildren().add(text(span, scale));
    }
    for (Span span : hint.hidden()) {
      Text text = text(span, scale);
      text.getStyleClass().add("answer-hidden");
      flow.getChildren().add(text);
    }
    return flow;
  }

  private static Node codeBlock(SelectableFlow flow) {
    VBox box = new VBox(flow);
    box.getStyleClass().add("answer-code-block");
    return box;
  }

  private static Text text(Span span, double scale) {
    Text text = new Text(span.text());
    text.getStyleClass().add("answer-span");
    text.setStyle(
        String.format(
            Locale.ROOT, "-fx-font-size: %.1fpx;", (span.code() ? CODE_SIZE : TEXT_SIZE) * scale));
    if (span.bold()) {
      text.getStyleClass().add("answer-bold");
    }
    if (span.italic()) {
      text.getStyleClass().add("answer-italic");
    }
    if (span.code()) {
      text.getStyleClass().add("answer-code");
    }
    return text;
  }
}
