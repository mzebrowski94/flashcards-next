package dev.projectf.ui.shell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.projectf.ui.shell.AnswerBlock.Span;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

final class AnswerBlockTest {

  private static final String BULLET = AnswerMarkdown.BULLET;

  private static final String ANSWER =
      """
      Use a **sorted set** when order matters.

      - Keep the keys unique
        1. nested item with many words
      - Two words

      ```
      list.add(1);
      list.get(0);
      list.clear();
      list.size();
      ```
      """;

  @Test
  void theHintShowsTheFirstWordsOfEveryBlockWithTheirStylesAndHidesTheRest() {
    assertThat(AnswerMarkdown.blocks(ANSWER))
        .extracting(
            AnswerBlock::depth,
            AnswerBlock::marker,
            block -> spans(block.hint(3).shown()),
            block -> spans(block.hint(3).hidden()))
        .containsExactly(
            tuple(0, "", "Use a |sorted[bold]", " set[bold]| when order matters."),
            tuple(1, BULLET, "Keep the keys", " unique"),
            tuple(2, "1.", "nested item with", " many words"),
            tuple(1, BULLET, "Two words", ""),
            tuple(
                0, "", "list.add(1);\nlist.get(0);\nlist.clear();[code]", "\nlist.size();[code]"));
  }

  @Test
  void theShownAndHiddenSpansTogetherAreTheWholeBlock() {
    List<AnswerBlock> blocks = AnswerMarkdown.blocks(ANSWER);

    assertThat(blocks)
        .extracting(block -> text(block.hint(1).shown()) + text(block.hint(1).hidden()))
        .containsExactlyElementsOf(blocks.stream().map(block -> text(block.spans())).toList());
  }

  @Test
  void aBlockOfExactlyTheWordCountShowsWholeAndTheWholeCountShowsEverything() {
    AnswerBlock block = AnswerMarkdown.blocks("one *two* three").get(0);

    assertThat(List.of(block.hint(3), block.hint(AnswerText.WHOLE)))
        .extracting(hint -> spans(hint.shown()), hint -> spans(hint.hidden()))
        .containsExactly(
            tuple("one |two[italic]| three", ""), tuple("one |two[italic]| three", ""));
  }

  private static String spans(List<Span> spans) {
    return spans.stream().map(AnswerBlockTest::span).collect(Collectors.joining("|"));
  }

  private static String text(List<Span> spans) {
    return spans.stream().map(Span::text).collect(Collectors.joining());
  }

  private static String span(Span span) {
    String style =
        (span.bold() ? "bold" : "") + (span.italic() ? "italic" : "") + (span.code() ? "code" : "");
    return style.isEmpty() ? span.text() : span.text() + "[" + style + "]";
  }
}
