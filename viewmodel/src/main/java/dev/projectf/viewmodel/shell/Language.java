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

  public static Language of(Locale systemLocale) {
    return systemLocale.getLanguage().equals(POLISH.locale.getLanguage()) ? POLISH : ENGLISH;
  }
}
