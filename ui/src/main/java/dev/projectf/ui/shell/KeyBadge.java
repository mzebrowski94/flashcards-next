package dev.projectf.ui.shell;

import javafx.scene.control.Label;

public final class KeyBadge extends Label {

  public KeyBadge(String key) {
    super(symbol(key));
    getStyleClass().add("key-badge");
    setMinWidth(USE_PREF_SIZE);
  }

  private static String symbol(String key) {
    return switch (key) {
      case "Left" -> "←";
      case "Right" -> "→";
      case "Up" -> "↑";
      case "Down" -> "↓";
      default -> key;
    };
  }
}
