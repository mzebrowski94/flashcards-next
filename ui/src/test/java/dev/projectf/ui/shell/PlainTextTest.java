package dev.projectf.ui.shell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.projectf.ui.shell.PlainText.Range;
import java.util.List;
import org.junit.jupiter.api.Test;

final class PlainTextTest {

  private static final String ANSWER =
      """
      A **List** keeps \\*order\\*:

      - `add` appends
        1. at the end
      - `get` reads

      ```
      list.add(1);
      list.get(0);
      ```
      """;

  private final PlainText answer = PlainText.of(AnswerMarkdown.blocks(ANSWER));

  @Test
  void copyingTheWholeAnswerGivesItsRenderedTextLineByLine() {
    assertThat(answer.copy(0, answer.length()).lines().toList())
        .extracting(line -> line)
        .containsExactly(
            "A List keeps *order*:",
            "• add appends",
            "  1. at the end",
            "• get reads",
            "list.add(1);",
            "list.get(0);");
  }

  @Test
  void aRangeStartingInsideARowLeavesItsMarkerOut() {
    int row = answer.blockStart(1);

    assertThat(answer.copy(row + 4, answer.blockStart(2) + 2).lines().toList())
        .extracting(line -> line)
        .containsExactly("appends", "  1. at");
  }

  @Test
  void aRangeDraggedBackwardsCopiesTheSameText() {
    int end = answer.blockStart(1) + 3;

    assertThat(answer.copy(end, 2))
        .isEqualTo(answer.copy(2, end))
        .isEqualTo("List keeps *order*:\n• add");
  }

  @Test
  void anEmptyRangeCopiesNothing() {
    assertThat(answer.copy(5, 5)).isEmpty();
  }

  @Test
  void aDoubleClickOffsetSelectsTheWordAroundIt() {
    PlainText question = PlainText.of("What is a List?");

    assertThat(List.of(question.word(11), question.word(4)))
        .extracting(Range::start, Range::end)
        .containsExactly(tuple(10, 14), tuple(4, 4));
    assertThat(question.copy(10, 14)).isEqualTo("List");
  }
}
