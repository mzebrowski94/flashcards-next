package dev.projectf.core.library;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/// Reads the Cards out of one Deck file.
public interface CardFormat {

  /// The provisional format: numbered bold question lines, each followed by its Markdown answer.
  static CardFormat provisional() {
    return new ProvisionalCardFormat();
  }

  /// Reads the Cards of `file`; each Card gets `deck` and `categoryPath` as its origin.
  ///
  /// @throws IOException when the file cannot be read or is not text in the expected encoding
  List<Card> read(Path file, String deck, List<String> categoryPath) throws IOException;
}
