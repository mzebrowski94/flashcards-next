package dev.projectf.core.library;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

final class ProvisionalCardFormat implements CardFormat {

  private static final Pattern QUESTION =
      Pattern.compile("^\\d+\\.\\s+\\*\\*(Q:\\s*)?(.+?)\\*\\*\\s*$");
  private static final String BOM = "\uFEFF";

  @Override
  public List<Card> read(Path file, String deck, List<String> categoryPath) throws IOException {
    String text = Files.readString(file, StandardCharsets.UTF_8);
    if (text.startsWith(BOM)) {
      text = text.substring(BOM.length());
    }
    List<Card> cards = new ArrayList<>();
    @Nullable String question = null;
    List<String> answer = new ArrayList<>();
    for (String line : text.lines().toList()) {
      Matcher matcher = QUESTION.matcher(line);
      if (matcher.matches()) {
        if (question != null) {
          cards.add(new Card(question, trimBlankLines(answer), deck, categoryPath));
        }
        question = matcher.group(2);
        answer.clear();
      } else if (question != null) {
        answer.add(line);
      }
    }
    if (question != null) {
      cards.add(new Card(question, trimBlankLines(answer), deck, categoryPath));
    }
    return cards;
  }

  private static String trimBlankLines(List<String> lines) {
    int from = 0;
    int to = lines.size();
    while (from < to && lines.get(from).isBlank()) {
      from++;
    }
    while (to > from && lines.get(to - 1).isBlank()) {
      to--;
    }
    return String.join("\n", lines.subList(from, to));
  }
}
