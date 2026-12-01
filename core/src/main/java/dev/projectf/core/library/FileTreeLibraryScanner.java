package dev.projectf.core.library;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class FileTreeLibraryScanner implements LibraryScanner {

  private static final String DECK_EXTENSION = ".md";

  private final CardFormat format;
  private final Comparator<String> byName;

  FileTreeLibraryScanner(CardFormat format, Locale locale) {
    this.format = format;
    Collator collator = Collator.getInstance(locale);
    this.byName = collator::compare;
  }

  @Override
  public Library scan(Path root) {
    List<UnreadableFile> unreadable = new ArrayList<>();
    Category content = scanFolder(root, "", List.of(), unreadable);
    return new Library(root, content.categories(), content.decks(), unreadable);
  }

  private Category scanFolder(
      Path folder, String name, List<String> categoryPath, List<UnreadableFile> unreadable) {
    List<Category> categories = new ArrayList<>();
    List<Deck> decks = new ArrayList<>();
    for (Path entry : entries(folder, unreadable)) {
      String entryName = entry.getFileName().toString();
      if (isHidden(entry, entryName)) {
        continue;
      }
      if (Files.isDirectory(entry)) {
        Category category =
            scanFolder(entry, entryName, append(categoryPath, entryName), unreadable);
        if (!category.categories().isEmpty() || !category.decks().isEmpty()) {
          categories.add(category);
        }
      } else if (isDeckFile(entryName)) {
        String deckName = entryName.substring(0, entryName.length() - DECK_EXTENSION.length());
        try {
          List<Card> cards = format.read(entry, deckName, categoryPath);
          if (!cards.isEmpty()) {
            decks.add(new Deck(deckName, entry, cards));
          }
        } catch (IOException e) {
          unreadable.add(new UnreadableFile(entry, reason(e)));
        }
      }
    }
    categories.sort(Comparator.comparing(Category::name, byName));
    decks.sort(Comparator.comparing(Deck::name, byName));
    return new Category(name, categories, decks);
  }

  private static List<Path> entries(Path folder, List<UnreadableFile> unreadable) {
    List<Path> entries = new ArrayList<>();
    try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
      stream.forEach(entries::add);
    } catch (IOException e) {
      unreadable.add(new UnreadableFile(folder, reason(e)));
    }
    return entries;
  }

  private static boolean isHidden(Path entry, String name) {
    if (name.startsWith(".")) {
      return true;
    }
    try {
      return Files.isHidden(entry);
    } catch (IOException e) {
      return false;
    }
  }

  private static boolean isDeckFile(String name) {
    int extensionStart = name.length() - DECK_EXTENSION.length();
    return extensionStart > 0
        && name.regionMatches(true, extensionStart, DECK_EXTENSION, 0, DECK_EXTENSION.length());
  }

  private static List<String> append(List<String> path, String name) {
    List<String> longer = new ArrayList<>(path);
    longer.add(name);
    return longer;
  }

  private static String reason(IOException e) {
    if (e instanceof CharacterCodingException) {
      return "not UTF-8 text";
    }
    String type = e.getClass().getSimpleName();
    String message = e.getMessage();
    return message == null ? type : type + ": " + message;
  }
}
