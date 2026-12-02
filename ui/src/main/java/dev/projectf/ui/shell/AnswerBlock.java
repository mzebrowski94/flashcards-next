package dev.projectf.ui.shell;

import java.util.ArrayList;
import java.util.List;

record AnswerBlock(Kind kind, int depth, String marker, List<Span> spans) {

  AnswerBlock {
    spans = List.copyOf(spans);
  }

  Hint hint(int words) {
    List<Span> shown = new ArrayList<>();
    List<Span> hidden = new ArrayList<>();
    int counted = 0;
    boolean inWord = false;
    for (Span span : spans) {
      String text = span.text();
      int cut = hidden.isEmpty() ? -1 : 0;
      for (int index = 0; cut < 0 && index < text.length(); index++) {
        boolean space = Character.isWhitespace(text.charAt(index));
        if (space && inWord && counted == words) {
          cut = index;
        } else if (!space && !inWord) {
          counted++;
        }
        inWord = !space;
      }
      if (cut < 0) {
        shown.add(span);
      } else {
        if (cut > 0) {
          shown.add(span.withText(text.substring(0, cut)));
        }
        hidden.add(span.withText(text.substring(cut)));
      }
    }
    return new Hint(shown, hidden);
  }

  enum Kind {
    TEXT,
    CODE
  }

  record Span(String text, boolean bold, boolean italic, boolean code) {

    Span withText(String other) {
      return new Span(other, bold, italic, code);
    }
  }

  record Hint(List<Span> shown, List<Span> hidden) {

    Hint {
      shown = List.copyOf(shown);
      hidden = List.copyOf(hidden);
    }
  }
}
