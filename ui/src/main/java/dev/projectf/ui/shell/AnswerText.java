package dev.projectf.ui.shell;

import dev.projectf.ui.shell.AnswerBlock.Kind;
import dev.projectf.ui.shell.AnswerBlock.Span;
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

  AnswerText(String markdown) {
    super(10);
    for (AnswerBlock block : AnswerMarkdown.blocks(markdown)) {
      getChildren().add(row(block));
    }
  }

  private static Node row(AnswerBlock block) {
    Node body = block.kind() == Kind.CODE ? codeBlock(block) : flow(block);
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

  private static TextFlow flow(AnswerBlock block) {
    TextFlow flow = new TextFlow();
    flow.getStyleClass().add("answer-flow");
    for (Span span : block.spans()) {
      flow.getChildren().add(text(span));
    }
    return flow;
  }

  private static Node codeBlock(AnswerBlock block) {
    TextFlow flow = flow(block);
    VBox box = new VBox(flow);
    box.getStyleClass().add("answer-code-block");
    return box;
  }

  private static Text text(Span span) {
    Text text = new Text(span.text());
    text.getStyleClass().add("answer-span");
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
