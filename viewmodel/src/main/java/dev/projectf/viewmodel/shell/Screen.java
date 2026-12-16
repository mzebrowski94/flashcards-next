package dev.projectf.viewmodel.shell;

public enum Screen {
  HOME("screen.home.title"),
  SESSION_SETUP("screen.sessionSetup.title"),
  ROUND("screen.round.title"),
  ROUND_SUMMARY("screen.roundSummary.title"),
  SETTINGS("screen.settings.title");

  private final String titleKey;

  Screen(String titleKey) {
    this.titleKey = titleKey;
  }

  String titleKey() {
    return titleKey;
  }
}
