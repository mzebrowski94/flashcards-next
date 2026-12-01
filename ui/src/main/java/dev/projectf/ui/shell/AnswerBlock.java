package dev.projectf.ui.shell;

import java.util.List;

record AnswerBlock(Kind kind, int depth, String marker, List<Span> spans) {

  AnswerBlock {
    spans = List.copyOf(spans);
  }

  enum Kind {
    TEXT,
    CODE
  }

  record Span(String text, boolean bold, boolean italic, boolean code) {}
}
