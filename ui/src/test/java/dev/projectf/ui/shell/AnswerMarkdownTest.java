package dev.projectf.ui.shell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.projectf.ui.shell.AnswerBlock.Kind;
import dev.projectf.ui.shell.AnswerBlock.Span;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

final class AnswerMarkdownTest {

  private static final String BULLET = AnswerMarkdown.BULLET;

  @Test
  void aSampleAnswerBecomesStyledSpansInListRows() throws IOException {
    List<AnswerBlock> blocks = AnswerMarkdown.blocks(fixture("sample-answer.md"));

    assertThat(blocks)
        .extracting(AnswerBlock::kind, AnswerBlock::depth, AnswerBlock::marker)
        .containsExactly(
            tuple(Kind.TEXT, 0, ""), tuple(Kind.TEXT, 1, BULLET), tuple(Kind.TEXT, 1, BULLET));
    assertThat(blocks.get(0).spans())
        .extracting(Span::text, AnswerMarkdownTest::style)
        .containsExactly(
            tuple("- ", "plain"),
            tuple("Java Development Kit (JDK)", "bold"),
            tuple(" - tools for developing Java applications.\nIt includes the JRE.", "plain"));
    assertThat(blocks.get(1).spans())
        .extracting(Span::text, AnswerMarkdownTest::style)
        .containsExactly(
            tuple("Java Runtime Environment (JRE)", "bold"),
            tuple(" - runs Java applications.", "plain"));
    assertThat(blocks.get(2).spans())
        .extracting(Span::text, AnswerMarkdownTest::style)
        .containsExactly(
            tuple("Java Virtual Machine (JVM)", "bold"),
            tuple(" - runs the ", "plain"),
            tuple("byte code", "code"),
            tuple(" with a ", "plain"),
            tuple("JIT", "italic"),
            tuple(" compiler.", "plain"));
  }

  @Test
  void nestedEmphasisCombinesBoldAndItalic() {
    assertThat(AnswerMarkdown.blocks("***both*** and **bold _italic_**").get(0).spans())
        .extracting(Span::text, AnswerMarkdownTest::style)
        .containsExactly(
            tuple("both", "bold italic"),
            tuple(" and ", "plain"),
            tuple("bold ", "bold"),
            tuple("italic", "bold italic"));
  }

  @Test
  void fencedAndIndentedCodeBecomeCodeBlocksWithoutTheTrailingNewline() {
    List<AnswerBlock> blocks =
        AnswerMarkdown.blocks("```java\nint x = 1;\nx++;\n```\n\n    indented();\n");

    assertThat(blocks)
        .extracting(AnswerBlock::kind, AnswerMarkdownTest::text)
        .containsExactly(tuple(Kind.CODE, "int x = 1;\nx++;"), tuple(Kind.CODE, "indented();"));
  }

  @Test
  void orderedListsKeepTheirNumbersAndNestOneLevelDeeper() {
    List<AnswerBlock> blocks =
        AnswerMarkdown.blocks("3. first\n4. second\n   1) inner\n   - - deep\n\n   more\n");

    assertThat(blocks)
        .extracting(AnswerBlock::depth, AnswerBlock::marker, AnswerMarkdownTest::text)
        .containsExactly(
            tuple(1, "3.", "first"),
            tuple(1, "4.", "second"),
            tuple(2, "1)", "inner"),
            tuple(2, BULLET, ""),
            tuple(3, BULLET, "deep"),
            tuple(1, "", "more"));
  }

  @Test
  void unsupportedMarkdownFallsBackToPlainText() {
    List<AnswerBlock> blocks =
        AnswerMarkdown.blocks(
            """
            # Heading

            > quoted [link](https://example.org) ![alt](i.png)

            ---

            <div>raw</div>

            an <b>inline</b> tag
            """);

    assertThat(blocks)
        .extracting(AnswerBlock::kind, AnswerMarkdownTest::text)
        .containsExactly(
            tuple(Kind.TEXT, "Heading"),
            tuple(Kind.TEXT, "quoted link alt"),
            tuple(Kind.TEXT, "<div>raw</div>"),
            tuple(Kind.TEXT, "an <b>inline</b> tag"));
  }

  private static String text(AnswerBlock block) {
    return block.spans().stream().map(Span::text).collect(Collectors.joining());
  }

  private static String style(Span span) {
    List<String> styles = new ArrayList<>();
    if (span.bold()) {
      styles.add("bold");
    }
    if (span.italic()) {
      styles.add("italic");
    }
    if (span.code()) {
      styles.add("code");
    }
    return styles.isEmpty() ? "plain" : String.join(" ", styles);
  }

  private static String fixture(String name) throws IOException {
    try (InputStream in =
        Objects.requireNonNull(AnswerMarkdownTest.class.getResourceAsStream(name), name)) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }
}
