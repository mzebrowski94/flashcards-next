package dev.projectf.ui.shell;

import dev.projectf.ui.shell.AnswerBlock.Span;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

final class PlainText {

  private static final String INDENT = "  ";

  private final List<Line> lines;

  private PlainText(List<Line> lines) {
    this.lines = List.copyOf(lines);
  }

  static PlainText of(String text) {
    return new PlainText(List.of(new Line("", text)));
  }

  static PlainText of(List<AnswerBlock> blocks) {
    List<Line> lines = new ArrayList<>();
    for (AnswerBlock block : blocks) {
      String prefix =
          block.depth() == 0 ? "" : INDENT.repeat(block.depth() - 1) + block.marker() + " ";
      lines.add(
          new Line(prefix, block.spans().stream().map(Span::text).collect(Collectors.joining())));
    }
    return new PlainText(lines);
  }

  int blocks() {
    return lines.size();
  }

  int blockStart(int block) {
    int start = 0;
    for (int index = 0; index < block; index++) {
      start += lines.get(index).text().length() + 1;
    }
    return start;
  }

  int blockLength(int block) {
    return lines.get(block).text().length();
  }

  int length() {
    return lines.isEmpty() ? 0 : blockStart(lines.size() - 1) + blockLength(lines.size() - 1);
  }

  String copy(int from, int to) {
    int start = Math.min(from, to);
    int end = Math.max(from, to);
    List<String> copied = new ArrayList<>();
    for (int block = 0; block < lines.size(); block++) {
      Line line = lines.get(block);
      int blockStart = blockStart(block);
      int blockEnd = blockStart + line.text().length();
      int low = Math.max(start, blockStart);
      int high = Math.min(end, blockEnd);
      if (low < high || (start <= blockStart && end > blockEnd)) {
        String part = line.text().substring(low - blockStart, high - blockStart);
        copied.add(low == blockStart ? line.prefix() + part : part);
      }
    }
    return String.join("\n", copied);
  }

  Range word(int offset) {
    for (int block = 0; block < lines.size(); block++) {
      int blockStart = blockStart(block);
      String text = lines.get(block).text();
      if (offset >= blockStart && offset <= blockStart + text.length()) {
        return word(text, offset - blockStart, blockStart);
      }
    }
    return new Range(offset, offset);
  }

  private static Range word(String text, int index, int blockStart) {
    BreakIterator words = BreakIterator.getWordInstance();
    words.setText(text);
    int at = Math.min(index, Math.max(0, text.length() - 1));
    if (text.isEmpty() || !Character.isLetterOrDigit(text.codePointAt(at))) {
      return new Range(blockStart + index, blockStart + index);
    }
    int end = words.following(at);
    int start = words.previous();
    return new Range(blockStart + start, blockStart + end);
  }

  record Range(int start, int end) {}

  private record Line(String prefix, String text) {}
}
