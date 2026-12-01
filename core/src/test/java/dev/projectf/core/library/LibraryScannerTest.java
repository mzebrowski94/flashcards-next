package dev.projectf.core.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.junit.jupiter.api.Test;

final class LibraryScannerTest {

  private static final Locale POLISH = Locale.forLanguageTag("pl-PL");

  private final Library library = scan("library", Locale.ENGLISH);

  @Test
  void listsCategoriesBeforeDecksEachInCaseInsensitiveOrder() {
    assertThat(library.categories())
        .extracting(Category::name)
        .containsExactly("Algebra", "biology", "Chemistry", "Encoding", "Unreadable");
    assertThat(library.decks()).extracting(Deck::name).containsExactly("Mixed");
  }

  @Test
  void ordersNamesByTheRulesOfTheGivenLocale() {
    Library collation = scan("collation", POLISH);

    assertThat(collation.decks())
        .extracting(Deck::name)
        .containsExactly("apple", "Banana", "Cyfry", "Ćwiczenia", "Dane");
  }

  @Test
  void readsCategoriesAtAnyDepthAndCountsTheCardsOfEachDeck() {
    Category biology = category(library.categories(), "biology");

    assertThat(biology.categories()).extracting(Category::name).containsExactly("Cells");
    assertThat(category(biology.categories(), "Cells").decks())
        .extracting(Deck::name, deck -> deck.cards().size())
        .containsExactly(tuple("Parts", 3));
    assertThat(category(library.categories(), "Algebra").decks())
        .extracting(Deck::name, deck -> deck.cards().size())
        .containsExactly(tuple("Basics", 2), tuple("vectors", 1));
  }

  @Test
  void leavesOutDecksWithoutCardsAndCategoriesWithoutDecks() {
    Category chemistry = category(library.categories(), "Chemistry");

    assertThat(chemistry.categories()).extracting(Category::name).isEmpty();
    assertThat(chemistry.decks()).extracting(Deck::name).containsExactly("atoms");
  }

  @Test
  void skipsHiddenFilesAndFolders() {
    assertThat(library.categories()).extracting(Category::name).doesNotContain(".drafts");
    assertThat(library.decks()).extracting(Deck::name).doesNotContain(".secret");
  }

  @Test
  void keepsMultiLineMarkdownAnswersAndIgnoresTextBeforeTheFirstQuestion() {
    Deck basics = category(library.categories(), "Algebra").decks().getFirst();

    assertThat(basics.cards())
        .extracting(Card::question, Card::answer)
        .containsExactly(
            tuple("What is 2 + 2?", "4"),
            tuple(
                "What is a variable?",
                "A name for a value.\n\n- it can change\n- it has a type\n\n```\nx = 1\n```"));
  }

  @Test
  void dropsTheQuestionPrefixWithOrWithoutASpace() {
    Deck parts =
        category(category(library.categories(), "biology").categories(), "Cells")
            .decks()
            .getFirst();

    assertThat(parts.cards())
        .extracting(Card::question)
        .containsExactly(
            "What does a cell membrane do?", "What is a nucleus?", "What is a ribosome?");
  }

  @Test
  void readsAFileWithAByteOrderMarkAndWindowsLineEndings() {
    Deck deck = category(library.categories(), "Encoding").decks().getFirst();

    assertThat(deck.cards())
        .extracting(Card::question, Card::answer)
        .containsExactly(
            tuple("Zażółć gęślą jaźń?", "**Bold** line one\nline two"), tuple("Second?", "Yes."));
  }

  @Test
  void givesEachCardItsDeckAndCategoryPath() {
    Deck parts =
        category(category(library.categories(), "biology").categories(), "Cells")
            .decks()
            .getFirst();

    assertThat(parts.cards())
        .extracting(Card::deck, Card::categoryPath)
        .containsOnly(tuple("Parts", List.of("biology", "Cells")));
    assertThat(library.decks().getFirst().cards())
        .extracting(Card::deck, Card::categoryPath)
        .containsExactly(tuple("Mixed", List.of()));
  }

  @Test
  void reportsAnUnreadableFileAndScansTheRest() {
    assertThat(library.unreadable())
        .extracting(file -> file.path().getFileName().toString(), UnreadableFile::reason)
        .containsExactly(tuple("Broken.md", "not UTF-8 text"));
    assertThat(category(library.categories(), "Unreadable").decks())
        .extracting(Deck::name)
        .containsExactly("Fine");
  }

  private static Library scan(String fixture, Locale locale) {
    URL folder = Objects.requireNonNull(LibraryScannerTest.class.getResource("/" + fixture));
    try {
      return LibraryScanner.fileTree(CardFormat.provisional(), locale)
          .scan(Path.of(folder.toURI()));
    } catch (URISyntaxException e) {
      throw new IllegalStateException(e);
    }
  }

  private static Category category(List<Category> categories, String name) {
    return categories.stream()
        .filter(category -> category.name().equals(name))
        .findFirst()
        .orElseThrow();
  }
}
