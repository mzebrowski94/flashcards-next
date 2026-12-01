package dev.projectf.core.library;

import java.nio.file.Path;
import java.util.Locale;

/// Reads a Library folder into its Categories, Decks and Cards; a plain synchronous call.
public interface LibraryScanner {

  /// Walks the folder tree, reads every `.md` file with `format` and orders names for `locale`.
  static LibraryScanner fileTree(CardFormat format, Locale locale) {
    return new FileTreeLibraryScanner(format, locale);
  }

  /// Scans `root`; a file that cannot be read is listed in the result and does not stop the scan.
  Library scan(Path root);
}
