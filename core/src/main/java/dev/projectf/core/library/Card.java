package dev.projectf.core.library;

import java.util.List;

public record Card(String question, String answer, String deck, List<String> categoryPath) {

  public Card {
    categoryPath = List.copyOf(categoryPath);
  }
}
