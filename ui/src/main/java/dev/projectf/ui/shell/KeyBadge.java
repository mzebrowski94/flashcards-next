package dev.projectf.ui.shell;

import javafx.scene.control.Label;

public final class KeyBadge extends Label {

  public KeyBadge(String key) {
    super(key);
    getStyleClass().add("key-badge");
    setMinWidth(USE_PREF_SIZE);
  }
}
