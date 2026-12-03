package dev.projectf.viewmodel.shell;

import java.util.Locale;

public enum Language {
  POLISH(Locale.forLanguageTag("pl")),
  ENGLISH(Locale.ENGLISH);

  private final Locale locale;

  Language(Locale locale) {
    this.locale = locale;
  }

  public Locale locale() {
    return locale;
  }

  Language other() {
    return this == POLISH ? ENGLISH : POLISH;
  }

  String pluralForm(int count) {
    if (count == 1) {
      return "one";
    }
    int lastDigit = count % 10;
    int lastTwoDigits = count % 100;
    boolean few = lastDigit >= 2 && lastDigit <= 4 && (lastTwoDigits < 12 || lastTwoDigits > 14);
    return this == POLISH && few ? "few" : "many";
  }

  public static Language of(Locale systemLocale) {
    return systemLocale.getLanguage().equals(POLISH.locale.getLanguage()) ? POLISH : ENGLISH;
  }
}
