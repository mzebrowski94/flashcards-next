package dev.projectf.core.library;

import java.util.List;

public record Category(String name, List<Category> categories, List<Deck> decks) {

  public Category {
    categories = List.copyOf(categories);
    decks = List.copyOf(decks);
  }
}
