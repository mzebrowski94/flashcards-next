package dev.projectf.core.library;

import java.nio.file.Path;
import java.util.List;

public record Deck(String name, Path file, List<Card> cards) {

  public Deck {
    cards = List.copyOf(cards);
  }
}
