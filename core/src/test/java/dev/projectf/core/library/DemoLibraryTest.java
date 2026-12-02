package dev.projectf.core.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.Locale;
import org.junit.jupiter.api.Test;

final class DemoLibraryTest {

  private final Library demo =
      LibraryScanner.fileTree(CardFormat.provisional(), Locale.ENGLISH)
          .scan(DemoLibrary.bundled().copy());

  @Test
  void scansIntoTwoCategoriesOfOneDeckWithFiveCardsEach() {
    assertThat(demo.categories())
        .extracting(
            Category::name,
            category -> category.decks().size(),
            category -> category.decks().getFirst().cards().size())
        .containsExactly(tuple("Best Practices", 1, 5), tuple("Java", 1, 5));
    assertThat(demo.decks()).extracting(Deck::name).isEmpty();
    assertThat(demo.unreadable()).extracting(UnreadableFile::path).isEmpty();
  }

  @Test
  void answersHoldAListInlineCodeAndACodeBlock() {
    assertThat(demo.categories())
        .extracting(category -> category.decks().getFirst().cards().getFirst().answer())
        .allSatisfy(answer -> assertThat(answer).contains("\n- ", "`", "```java"));
  }
}
