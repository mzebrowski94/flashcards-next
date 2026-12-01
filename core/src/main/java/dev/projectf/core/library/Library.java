package dev.projectf.core.library;

import java.nio.file.Path;
import java.util.List;

public record Library(
    Path root, List<Category> categories, List<Deck> decks, List<UnreadableFile> unreadable) {

  public Library {
    categories = List.copyOf(categories);
    decks = List.copyOf(decks);
    unreadable = List.copyOf(unreadable);
  }
}
