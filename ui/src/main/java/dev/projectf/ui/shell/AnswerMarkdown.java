package dev.projectf.ui.shell;

import dev.projectf.ui.shell.AnswerBlock.Kind;
import dev.projectf.ui.shell.AnswerBlock.Span;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.IntFunction;
import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.BulletList;
import org.commonmark.node.Code;
import org.commonmark.node.Emphasis;
import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.HardLineBreak;
import org.commonmark.node.Heading;
import org.commonmark.node.HtmlBlock;
import org.commonmark.node.HtmlInline;
import org.commonmark.node.IndentedCodeBlock;
import org.commonmark.node.ListBlock;
import org.commonmark.node.Node;
import org.commonmark.node.OrderedList;
import org.commonmark.node.Paragraph;
import org.commonmark.node.SoftLineBreak;
import org.commonmark.node.StrongEmphasis;
import org.commonmark.node.Text;
import org.commonmark.parser.Parser;

final class AnswerMarkdown {

  static final String BULLET = "•";

  private static final Parser PARSER = Parser.builder().build();

  private AnswerMarkdown() {}

  static List<AnswerBlock> blocks(String markdown) {
    BlockCollector collector = new BlockCollector();
    PARSER.parse(markdown).accept(collector);
    return List.copyOf(collector.blocks);
  }

  private static final class BlockCollector extends AbstractVisitor {

    private final List<AnswerBlock> blocks = new ArrayList<>();
    private final List<Span> spans = new ArrayList<>();
    private int depth;
    private String marker = "";
    private boolean bold;
    private boolean italic;

    @Override
    public void visit(Paragraph paragraph) {
      visitChildren(paragraph);
      flush(Kind.TEXT);
    }

    @Override
    public void visit(Heading heading) {
      visitChildren(heading);
      flush(Kind.TEXT);
    }

    @Override
    public void visit(HtmlBlock htmlBlock) {
      add(htmlBlock.getLiteral().stripTrailing(), false);
      flush(Kind.TEXT);
    }

    @Override
    public void visit(FencedCodeBlock codeBlock) {
      code(codeBlock.getLiteral());
    }

    @Override
    public void visit(IndentedCodeBlock codeBlock) {
      code(codeBlock.getLiteral());
    }

    @Override
    public void visit(BulletList list) {
      items(list, index -> BULLET);
    }

    @Override
    public void visit(OrderedList list) {
      int start = Objects.requireNonNullElse(list.getMarkerStartNumber(), 1);
      String delimiter = Objects.requireNonNullElse(list.getMarkerDelimiter(), ".");
      items(list, index -> (start + index) + delimiter);
    }

    @Override
    public void visit(Text text) {
      add(text.getLiteral(), false);
    }

    @Override
    public void visit(Code code) {
      add(code.getLiteral(), true);
    }

    @Override
    public void visit(HtmlInline html) {
      add(html.getLiteral(), false);
    }

    @Override
    public void visit(SoftLineBreak softLineBreak) {
      add(" ", false);
    }

    @Override
    public void visit(HardLineBreak hardLineBreak) {
      add("\n", false);
    }

    @Override
    public void visit(Emphasis emphasis) {
      boolean outer = italic;
      italic = true;
      visitChildren(emphasis);
      italic = outer;
    }

    @Override
    public void visit(StrongEmphasis strongEmphasis) {
      boolean outer = bold;
      bold = true;
      visitChildren(strongEmphasis);
      bold = outer;
    }

    private void items(ListBlock list, IntFunction<String> markerOf) {
      if (!marker.isEmpty()) {
        flush(Kind.TEXT);
      }
      depth++;
      int index = 0;
      for (Node item = list.getFirstChild(); item != null; item = item.getNext()) {
        marker = markerOf.apply(index++);
        visitChildren(item);
        if (!marker.isEmpty()) {
          flush(Kind.TEXT);
        }
      }
      depth--;
    }

    private void code(String literal) {
      spans.add(new Span(literal.stripTrailing(), false, false, true));
      flush(Kind.CODE);
    }

    private void add(String text, boolean code) {
      Span span = new Span(text, bold, italic, code);
      int last = spans.size() - 1;
      if (last >= 0 && sameStyle(spans.get(last), span)) {
        spans.set(last, new Span(spans.get(last).text() + text, bold, italic, code));
      } else {
        spans.add(span);
      }
    }

    private static boolean sameStyle(Span a, Span b) {
      return a.bold() == b.bold() && a.italic() == b.italic() && a.code() == b.code();
    }

    private void flush(Kind kind) {
      blocks.add(new AnswerBlock(kind, depth, marker, spans));
      spans.clear();
      marker = "";
    }
  }
}
